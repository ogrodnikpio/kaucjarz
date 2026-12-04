package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Testy kryteriów US-KUR-03 (zgłoszenie kuriera i akceptacja przez admina). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class ZgloszenieKurieraTest {

    static final RequestPostProcessor ADMIN = user("ola@example.com").roles("ADMIN");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired WorekRepository worki;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired OperacjaSaldaRepository operacje;
    @Autowired MigracjaStrefKuriera migracja;
    @Autowired JdbcTemplate jdbc;

    Strefa testowo;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacje.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        testowo = strefy.save(new Strefa("Testowo", Set.of("80-100")));
        strefy.save(new Strefa("Drugowo", Set.of("80-200")));
        Strefa wylaczona = new Strefa("Wyłączone", Set.of("80-900"));
        wylaczona.wylacz();
        strefy.save(wylaczona);
    }

    /** Zgłoszenie z zaznaczonymi dzielnicami (każda zaznaczona to osobny parametr „strefy”, jak z przeglądarki). */
    private MockHttpServletRequestBuilder zgloszenie(String email, String... strefyKandydata) {
        return post("/zostan-kurierem").with(csrf())
                .param("email", email).param("haslo", "tajnehaslo").param("imie", "Jan")
                .param("strefy", strefyKandydata).param("_strefy", "on").param("zgodaPolityka", "true");
    }

    private Konto jan() {
        return konta.findByEmail("jan@example.com").orElseThrow();
    }

    @Test
    void ka1_zgloszenieTworzyNieaktywneKontoKuriera() throws Exception {
        mvc.perform(get("/zostan-kurierem"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("type=\"checkbox\"")))
                .andExpect(content().string(containsString("zaznacz jedną lub kilka dzielnic")))
                .andExpect(content().string(containsString("Testowo")))
                .andExpect(content().string(containsString("Drugowo")))
                .andExpect(content().string(not(containsString("Wyłączone"))));
        mvc.perform(zgloszenie(" Jan@Example.com", "Testowo", "Drugowo", "Testowo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("czeka na akceptację")))
                .andExpect(unauthenticated());   // nie logujemy kandydata od razu
        Konto k = jan();
        assertThat(k.getRola()).isEqualTo(Rola.KURIER);
        assertThat(k.getStatus()).isEqualTo(StatusKonta.OCZEKUJE);
        // KA1: wszystkie zaznaczone dzielnice, powtórzenie zapisane raz, alfabetycznie
        assertThat(k.getStrefyKuriera()).containsExactly("Drugowo", "Testowo");
        assertThat(k.getHasloHash()).startsWith("$2");   // BCrypt, jak w US-B2C-01
    }

    @Test
    void ka2_bledneDaneIZajetyEmail() throws Exception {
        // KA2: jedna dobra i jedna wyłączona dzielnica -> błąd, a zaznaczenia zostają w formularzu
        mvc.perform(zgloszenie("jan@example.com", "Testowo", "Wyłączone"))
                .andExpect(model().attributeHasFieldErrors("formularz", "strefy"))
                .andExpect(content().string(containsString("Wybierz dzielnice z listy")))
                .andExpect(content().string(containsString("checked")));
        // KA2: żadna dzielnica nie zaznaczona (przeglądarka wysyła wtedy tylko znacznik _strefy)
        mvc.perform(zgloszenie("jan@example.com"))
                .andExpect(model().attributeHasFieldErrors("formularz", "strefy"))
                .andExpect(content().string(containsString("Wybierz co najmniej jedną dzielnicę")));
        mvc.perform(post("/zostan-kurierem").with(csrf()).param("email", "zly").param("haslo", "krotkie"))
                .andExpect(model().attributeHasFieldErrors("formularz", "email", "haslo", "imie", "strefy", "zgodaPolityka"));
        assertThat(konta.count()).isZero();

        mvc.perform(zgloszenie("jan@example.com", "Testowo"));
        mvc.perform(zgloszenie("jan@example.com", "Testowo"))
                .andExpect(content().string(containsString("Konto z tym adresem już istnieje")));
        assertThat(konta.count()).isEqualTo(1);
    }

    @Test
    void ka3_nieaktywneKontoSieNieLoguje() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Testowo"));
        mvc.perform(formLogin("/logowanie").userParameter("email").user("jan@example.com").password("tajnehaslo"))
                .andExpect(redirectedUrl("/logowanie?nieaktywne"))
                .andExpect(unauthenticated());
        // złe hasło: ogólny komunikat, bez zdradzania, że zgłoszenie istnieje
        mvc.perform(formLogin("/logowanie").userParameter("email").user("jan@example.com").password("zlehaslo1"))
                .andExpect(redirectedUrl("/logowanie?blad"));
        mvc.perform(get("/logowanie").param("nieaktywne", ""))
                .andExpect(content().string(containsString("Konto kuriera nie jest jeszcze aktywne")));
    }

    @Test
    void ka4_ka5_adminAkceptujeIKurierSieLoguje() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Testowo", "Drugowo"));
        mvc.perform(get("/admin").with(ADMIN)).andExpect(content().string(containsString("Kurierzy")));
        mvc.perform(get("/admin/kurierzy").with(ADMIN))
                .andExpect(content().string(containsString("jan@example.com")))
                .andExpect(content().string(containsString("chce jeździć: <span>Drugowo, Testowo</span>")))
                .andExpect(content().string(containsString("Akceptuj")));
        // przed akceptacją nie ma go na liście do przypisania (KA5)
        mvc.perform(get("/admin/zlecenia").with(ADMIN)).andExpect(content().string(not(containsString(">Jan<"))));

        mvc.perform(post("/admin/kurierzy/" + jan().getId() + "/akceptuj").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/kurierzy"));
        assertThat(jan().getStatus()).isEqualTo(StatusKonta.AKTYWNE);
        mvc.perform(formLogin("/logowanie").userParameter("email").user("jan@example.com").password("tajnehaslo"))
                .andExpect(authenticated().withRoles("KURIER"));
        mvc.perform(get("/").with(user("jan@example.com").roles("KURIER"))).andExpect(redirectedUrl("/kurier"));
        // KA4: aktywny kurier na liście z dzielnicami
        mvc.perform(get("/admin/kurierzy").with(ADMIN))
                .andExpect(content().string(containsString("· <span>Drugowo, Testowo</span>")));
    }

    @Test
    void ka6_przyPrzypisywaniuAdminWidziDzielniceKuriera() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Testowo", "Drugowo"));
        mvc.perform(post("/admin/kurierzy/" + jan().getId() + "/akceptuj").with(csrf()).with(ADMIN));
        konta.save(new Konto("bez@example.com", "x", "Ewa", Rola.KURIER, StalyZegar.TERAZ));   // kurier bez dzielnic
        Konto anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        zlecenia.save(new Zlecenie(anna, testowo, "Testowa 1", "80-100", "Gdańsk", null,
                LocalDate.of(2026, 12, 5), OknoOdbioru.OKNO_10_12, 2, null, StalyZegar.TERAZ));

        mvc.perform(get("/admin/zlecenia").param("dzien", "2026-12-05").with(ADMIN))
                .andExpect(content().string(containsString(">Jan (Drugowo, Testowo)</option>")))
                .andExpect(content().string(containsString(">Ewa</option>")));
    }

    @Test
    void ka7_jednaDzielnicaZeStarejBazyPrzechodziNaListe() {
        Konto stary = konta.save(new Konto("stary@example.com", "x", "Piotr", Rola.KURIER, StalyZegar.TERAZ));
        // tak wyglądał wiersz zapisany przez poprzednią wersję aplikacji
        jdbc.update("update konto set strefa_kuriera = ? where id = ?", "Testowo", stary.getId());

        assertThat(migracja.przenies()).isEqualTo(1);
        Konto po = konta.findById(stary.getId()).orElseThrow();
        assertThat(po.getStrefyKuriera()).isEqualTo(List.of("Testowo"));
        assertThat(jdbc.queryForObject("select strefa_kuriera from konto where id = ?", String.class, stary.getId()))
                .isNull();
        // drugie uruchomienie nic już nie zmienia
        assertThat(migracja.przenies()).isZero();
        assertThat(konta.findById(stary.getId()).orElseThrow().getStrefyKuriera()).containsExactly("Testowo");
    }

    @Test
    void ka4_odrzucenieIPonownaDecyzja() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Testowo"));
        Long id = jan().getId();
        mvc.perform(post("/admin/kurierzy/" + id + "/odrzuc").with(csrf()).with(ADMIN));
        assertThat(jan().getStatus()).isEqualTo(StatusKonta.ODRZUCONE);
        mvc.perform(post("/admin/kurierzy/" + id + "/akceptuj").with(csrf()).with(ADMIN))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("blad", "To zgłoszenie zostało już rozpatrzone."));
        assertThat(jan().getStatus()).isEqualTo(StatusKonta.ODRZUCONE);
        mvc.perform(formLogin("/logowanie").userParameter("email").user("jan@example.com").password("tajnehaslo"))
                .andExpect(redirectedUrl("/logowanie?nieaktywne"));
    }

    @Test
    void tylkoAdminDecyduje() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Testowo"));
        mvc.perform(post("/admin/kurierzy/" + jan().getId() + "/akceptuj").with(csrf())
                .with(user("k@example.com").roles("KURIER"))).andExpect(status().isForbidden());
        assertThat(jan().getStatus()).isEqualTo(StatusKonta.OCZEKUJE);
    }
}
