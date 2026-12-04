package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;

/**
 * Testy kryteriów US-KUR-02 (potwierdzenie odbioru) oraz US-B2C-04 KA3 (kody worków u klienta).
 * Od zmiany Z-6 (2026-12-04) kody nadaje aplikacja przy zamówieniu, a kurier zaznacza odebrane worki z listy.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class PotwierdzenieOdbioruTest {

    static final RequestPostProcessor MAREK = user("marek@example.com").roles("KURIER");
    static final RequestPostProcessor KASIA = user("kasia@example.com").roles("KURIER");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired TransactionTemplate tx;
    @Autowired KodyWorkowService kody;

    Konto anna, marek;
    Strefa strefa;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        marek = konta.save(new Konto("marek@example.com", "x", "Marek", Rola.KURIER, StalyZegar.TERAZ));
        konta.save(new Konto("kasia@example.com", "x", "Kasia", Rola.KURIER, StalyZegar.TERAZ));
        strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
    }

    /** Kurs Marka na dziś z zamówionymi 3 workami; kody KW-100001..KW-100003 nadane jak przy zamówieniu. */
    private Zlecenie kursMarka() {
        Zlecenie z = new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                LocalDate.of(2026, 12, 3), OknoOdbioru.OKNO_10_12, 3, null, StalyZegar.TERAZ);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, StalyZegar.TERAZ, null);
        z.przypiszKurieraDemo(marek);
        z = zlecenia.save(z);
        kody.nadajKody(z);
        return z;
    }

    private List<Worek> workiZlecenia(Zlecenie z) {
        return worki.findByZlecenieIdOrderByKod(z.getId());
    }

    /** Formularz odbioru tak, jak wysyła go strona: wiersz na każdy worek, zaznaczone podane numery wierszy. */
    private MockHttpServletRequestBuilder odbior(Zlecenie z, RequestPostProcessor kto, int... zaznaczone) {
        MockHttpServletRequestBuilder req = post("/kurier/zlecenia/" + z.getId() + "/odbior").with(csrf()).with(kto);
        List<Worek> lista = workiZlecenia(z);
        for (int i = 0; i < lista.size(); i++) {
            req.param("worki[" + i + "].id", lista.get(i).getId().toString());
            req.param("worki[" + i + "].kod", lista.get(i).getKod());
        }
        for (int i : zaznaczone) {
            req.param("worki[" + i + "].odebrany", "true");
        }
        return req;
    }

    private MockHttpServletRequestBuilder odbior(Zlecenie z, int... zaznaczone) {
        return odbior(z, MAREK, zaznaczone);
    }

    private StatusZlecenia statusZBazy(Zlecenie z) {
        return zlecenia.findById(z.getId()).orElseThrow().getStatus();
    }

    @Test
    void ka1_kurierWidziKodyWorkowZlecenia() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(get("/kurier/zlecenia/" + z.getId()).with(MAREK))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Potwierdź odbiór")))
                .andExpect(content().string(containsString("<code>KW-100001</code>")))
                .andExpect(content().string(containsString("<code>KW-100003</code>")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("placeholder=\"KW-000123\""))));
    }

    @Test
    void ka1_zaznaczenieWszystkichZmieniaStatusICzas() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(odbior(z, 0, 1, 2).param("worki[1].notatka", "przepełniony"))
                .andExpect(redirectedUrl("/kurier"));

        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.ODEBRANE);
        assertThat(workiZlecenia(z)).allMatch(Worek::isOdebrany);
        // KA4: notatka do konkretnego worka
        assertThat(workiZlecenia(z).get(1).getNotatkaDlaHuba()).isEqualTo("przepełniony");
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            assertThat(zz.kiedyStatus(StatusZlecenia.ODEBRANE)).contains(StalyZegar.TERAZ);
            assertThat(zz.getLiczbaOdebranychWorkow()).isEqualTo(3);
        });
    }

    @Test
    void ka2_bezZaznaczeniaNicSieNieZapisuje() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(odbior(z))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Zaznacz co najmniej jeden worek")))
                .andExpect(content().string(containsString("<code>KW-100002</code>")));   // lista dalej widoczna
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.PRZYPISANE);
        assertThat(workiZlecenia(z)).allMatch(w -> w.getStan().equals("czeka na odbiór"));
    }

    @Test
    void ka2_workaZInnegoZleceniaNieDaSieDodac() throws Exception {
        Zlecenie z = kursMarka();
        Zlecenie inne = kursMarka();
        Long obcy = workiZlecenia(inne).get(0).getId();
        // ręcznie spreparowany formularz: jedyny zaznaczony wiersz wskazuje worek z innego zlecenia -> pomijany
        // (MockMvc .param() dopisuje wartość, więc budujemy żądanie od zera)
        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/odbior").with(csrf()).with(MAREK)
                        .param("worki[0].id", obcy.toString()).param("worki[0].odebrany", "true"))
                .andExpect(content().string(containsString("Zaznacz co najmniej jeden worek")));
        assertThat(workiZlecenia(inne).get(0).getStan()).isEqualTo("czeka na odbiór");
    }

    @Test
    void ka3_mniejWorkowWymagaNotatkiAResztaJestNieodebrana() throws Exception {
        Zlecenie z = kursMarka();   // zamówiono 3
        mvc.perform(odbior(z, 0, 2))
                .andExpect(model().attributeHasFieldErrors("formularz", "notatka"))
                .andExpect(content().string(containsString("Zamówiono 3, zabierasz 2")));
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.PRZYPISANE);

        mvc.perform(odbior(z, 0, 2).param("notatka", "klient wydał 2 zamiast 3"))
                .andExpect(redirectedUrl("/kurier"));
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.ODEBRANE);
        assertThat(workiZlecenia(z)).extracting(Worek::getStan)
                .containsExactly("odebrany", "nieodebrany", "odebrany");
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            assertThat(zz.getNotatkaKuriera()).isEqualTo("klient wydał 2 zamiast 3");
            assertThat(zz.getLiczbaOdebranychWorkow()).isEqualTo(2);
        });
    }

    @Test
    void ka4_kurierNieLiczyOpakowan() throws Exception {
        Zlecenie z = kursMarka();
        String html = mvc.perform(get("/kurier/zlecenia/" + z.getId()).with(MAREK))
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Notatka dla huba").contains("Nie licz i nie przesypuj opakowań")
                .doesNotContain("name=\"liczbaOpakowan");
    }

    @Test
    void ka5_nieudanyOdbiorZPowodemWracaDoAdmina() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/nieodebrane").with(csrf()).with(MAREK)
                        .param("powod", "BRAK_DOSTEPU"))
                .andExpect(redirectedUrl("/kurier"));
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.NIEODEBRANE);

        // admin widzi je w „do przypisania” z powodem (US-ADM-01 KA1, KA4)
        mvc.perform(get("/admin/zlecenia").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(content().string(containsString("Brak dostępu do budynku")));
        // klient widzi powód (US-B2C-04 KA5)
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(user("anna@example.com").roles("KLIENT")))
                .andExpect(content().string(containsString("Brak dostępu do budynku")));
    }

    @Test
    void ka5_bezPowoduNieZapisuje() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/nieodebrane").with(csrf()).with(MAREK))
                .andExpect(redirectedUrl("/kurier/zlecenia/" + z.getId()));
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.PRZYPISANE);
    }

    @Test
    void ka6_cudzyKursToOdmowaDostepu() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(get("/kurier/zlecenia/" + z.getId()).with(KASIA)).andExpect(status().isForbidden());
        mvc.perform(odbior(z, KASIA, 0, 1, 2)).andExpect(status().isForbidden());
        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/nieodebrane").with(csrf()).with(KASIA)
                        .param("powod", "BRAK_KLIENTA"))
                .andExpect(status().isForbidden());
        assertThat(statusZBazy(z)).isEqualTo(StatusZlecenia.PRZYPISANE);
    }

    @Test
    void drugiePotwierdzenieTegoSamegoKursuNicNieZmienia() throws Exception {
        Zlecenie z = kursMarka();
        mvc.perform(odbior(z, 0, 1).param("notatka", "jeden mniej"));
        mvc.perform(odbior(z, 0, 1, 2))
                .andExpect(content().string(containsString("nie czeka już na odbiór")));
        assertThat(workiZlecenia(z).get(2).getStan()).isEqualTo("nieodebrany");
    }

    @Test
    void b2c04_ka3_klientWidziKodyIStanWorkow() throws Exception {
        Zlecenie z = kursMarka();
        var anna = user("anna@example.com").roles("KLIENT");
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(anna))
                .andExpect(content().string(containsString("<code class=\"fs-5\">KW-100001</code>")))
                .andExpect(content().string(containsString("Wypisz markerem")))
                .andExpect(content().string(containsString("czeka na odbiór")));
        mvc.perform(odbior(z, 0, 1).param("notatka", "klient wydał 2 zamiast 3"));
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(anna))
                .andExpect(content().string(containsString("<code class=\"fs-5\">KW-100003</code>")))
                .andExpect(content().string(containsString("nieodebrany")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Wypisz markerem"))))
                .andExpect(content().string(containsString("klient wydał 2 zamiast 3")));
    }
}
