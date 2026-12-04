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

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.WorekRepository;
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

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacje.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        strefy.save(new Strefa("Testowo", Set.of("80-100")));
        Strefa wylaczona = new Strefa("Wyłączone", Set.of("80-900"));
        wylaczona.wylacz();
        strefy.save(wylaczona);
    }

    private MockHttpServletRequestBuilder zgloszenie(String email, String strefa) {
        return post("/zostan-kurierem").with(csrf())
                .param("email", email).param("haslo", "tajnehaslo").param("imie", "Jan")
                .param("strefa", strefa).param("zgodaPolityka", "true");
    }

    private Konto jan() {
        return konta.findByEmail("jan@example.com").orElseThrow();
    }

    @Test
    void ka1_zgloszenieTworzyNieaktywneKontoKuriera() throws Exception {
        mvc.perform(get("/zostan-kurierem"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Testowo")))
                .andExpect(content().string(not(containsString("Wyłączone"))));
        mvc.perform(zgloszenie(" Jan@Example.com", "Testowo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("czeka na akceptację")))
                .andExpect(unauthenticated());   // nie logujemy kandydata od razu
        Konto k = jan();
        assertThat(k.getRola()).isEqualTo(Rola.KURIER);
        assertThat(k.getStatus()).isEqualTo(StatusKonta.OCZEKUJE);
        assertThat(k.getStrefaKuriera()).isEqualTo("Testowo");
        assertThat(k.getHasloHash()).startsWith("$2");   // BCrypt, jak w US-B2C-01
    }

    @Test
    void ka2_bledneDaneIZajetyEmail() throws Exception {
        mvc.perform(zgloszenie("jan@example.com", "Wyłączone"))
                .andExpect(model().attributeHasFieldErrors("formularz", "strefa"));
        mvc.perform(post("/zostan-kurierem").with(csrf()).param("email", "zly").param("haslo", "krotkie"))
                .andExpect(model().attributeHasFieldErrors("formularz", "email", "haslo", "imie", "strefa", "zgodaPolityka"));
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
        mvc.perform(zgloszenie("jan@example.com", "Testowo"));
        mvc.perform(get("/admin").with(ADMIN)).andExpect(content().string(containsString("Kurierzy")));
        mvc.perform(get("/admin/kurierzy").with(ADMIN))
                .andExpect(content().string(containsString("jan@example.com")))
                .andExpect(content().string(containsString("chce jeździć: <span>Testowo</span>")))
                .andExpect(content().string(containsString("Akceptuj")));
        // przed akceptacją nie ma go na liście do przypisania (KA5)
        mvc.perform(get("/admin/zlecenia").with(ADMIN)).andExpect(content().string(not(containsString(">Jan<"))));

        mvc.perform(post("/admin/kurierzy/" + jan().getId() + "/akceptuj").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/kurierzy"));
        assertThat(jan().getStatus()).isEqualTo(StatusKonta.AKTYWNE);
        mvc.perform(formLogin("/logowanie").userParameter("email").user("jan@example.com").password("tajnehaslo"))
                .andExpect(authenticated().withRoles("KURIER"));
        mvc.perform(get("/").with(user("jan@example.com").roles("KURIER"))).andExpect(redirectedUrl("/kurier"));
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
