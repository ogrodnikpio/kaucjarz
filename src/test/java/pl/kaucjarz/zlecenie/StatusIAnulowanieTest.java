package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;

/**
 * Testy kryteriów US-B2C-04 (status zlecenia) i US-B2C-08 (anulowanie).
 * „Teraz” to czwartek 3.12.2026, 20:00 dokładnie (StalyZegar).
 * Odbiór 4.12 -> termin anulowania 3.12 20:00 właśnie minął. Odbiór 5.12 -> można anulować do 4.12 20:00.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class StatusIAnulowanieTest {

    static final RequestPostProcessor ANNA = user("anna@example.com").roles("KLIENT");
    static final RequestPostProcessor EWA = user("ewa@example.com").roles("KLIENT");
    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired TransactionTemplate tx;

    Konto anna;
    Strefa strefa;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();     // worki wskazują na zlecenia, więc najpierw one
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, TERAZ));
        konta.save(new Konto("ewa@example.com", "x", "Ewa", Rola.KLIENT, TERAZ));
        strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
    }

    private Zlecenie zlecenieAnny(LocalDate dzien, Instant zamowiono) {
        return zlecenia.save(new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                dzien, OknoOdbioru.OKNO_10_12, 2, null, zamowiono));
    }

    private StatusZlecenia statusZBazy(Long id) {
        return zlecenia.findById(id).orElseThrow().getStatus();
    }

    // ---------- US-B2C-04 ----------

    @Test
    void b2c04_ka1_listaOdNajnowszychZNumeremTerminemWorkamiIStatusem() throws Exception {
        Zlecenie starsze = zlecenieAnny(LocalDate.of(2026, 12, 8), TERAZ.minus(Duration.ofDays(2)));
        Zlecenie nowsze = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ.minus(Duration.ofHours(1)));

        String html = mvc.perform(get("/klient/zlecenia").with(ANNA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("niedziela, 6 grudnia")))
                .andExpect(content().string(containsString("10:00–12:00")))
                .andExpect(content().string(containsString("worki: <span>2</span>")))
                .andExpect(content().string(containsString("Zamówione")))
                .andReturn().getResponse().getContentAsString();
        assertThat(html.indexOf(nowsze.getNumer())).isLessThan(html.indexOf(starsze.getNumer()));
    }

    @Test
    void b2c04_ka1_klientWidziTylkoSwojeZlecenia() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ);
        mvc.perform(get("/klient/zlecenia").with(EWA))
                .andExpect(content().string(not(containsString(z.getNumer()))))
                .andExpect(content().string(containsString("Nie masz jeszcze zleceń")));
    }

    @Test
    void b2c04_ka2_osStatusowZDataOsiagnietegoKroku() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ);   // 3 gru 20:00
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Zamówione")))
                .andExpect(content().string(containsString("Przypisane do kuriera")))
                .andExpect(content().string(containsString("Rozliczone")))
                .andExpect(content().string(containsString("3 gru, 20:00")));
    }

    @Test
    void b2c04_ka2_kazdaZmianaStatusuTrafiaDoHistorii() {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ);
        tx.executeWithoutResult(s -> zlecenia.findById(z.getId()).orElseThrow()
                .ustawStatusDemo(StatusZlecenia.PRZYPISANE, TERAZ.plusSeconds(60), null));
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            assertThat(zz.getHistoria()).extracting(ZmianaStatusu::getStatus)
                    .containsExactly(StatusZlecenia.ZAMOWIONE, StatusZlecenia.PRZYPISANE);
            assertThat(zz.kiedyStatus(StatusZlecenia.PRZYPISANE)).contains(TERAZ.plusSeconds(60));
        });
    }

    @Test
    void b2c04_ka5_nieodebranePokazujePowodKuriera() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ);
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            zz.ustawStatusDemo(StatusZlecenia.PRZYPISANE, TERAZ, null);
            zz.ustawStatusDemo(StatusZlecenia.NIEODEBRANE, TERAZ.plusSeconds(60), "brak klienta pod adresem");
        });
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("Nieodebrane")))
                .andExpect(content().string(containsString("brak klienta pod adresem")));
    }

    @Test
    void b2c04_ka6_cudzeZlecenieToOdmowaDostepu() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 6), TERAZ);
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(EWA))
                .andExpect(status().isForbidden());
        // nieistniejący numer wygląda tak samo, żeby nie dało się zgadywać numerów
        mvc.perform(get("/klient/zlecenia/999999").with(EWA))
                .andExpect(status().isForbidden());
    }

    // ---------- US-B2C-08 ----------

    @Test
    void b2c08_ka1_anulowaniePrzedTerminemZmieniaStatusIZapisujeDate() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 5), TERAZ.minus(Duration.ofHours(1)));

        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("data-bs-target=\"#oknoAnulowania\"")))
                .andExpect(content().string(containsString("Bezpłatnie do <span>piątek, 4 grudnia, 20:00</span>")));

        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(ANNA))
                .andExpect(redirectedUrl("/klient/zlecenia/" + z.getId()))
                .andExpect(flash().attribute("komunikat", "Zlecenie " + z.getNumer() + " zostało anulowane."));

        assertThat(statusZBazy(z.getId())).isEqualTo(StatusZlecenia.ANULOWANE);
        tx.executeWithoutResult(s -> assertThat(zlecenia.findById(z.getId()).orElseThrow()
                .kiedyStatus(StatusZlecenia.ANULOWANE)).contains(TERAZ));

        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("Zlecenie anulowane <span>3 grudnia 2026, 20:00</span>")))
                .andExpect(content().string(not(containsString("Anuluj zlecenie</button>"))));
    }

    @Test
    void b2c08_ka1_przypisaneTezMoznaAnulowac() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 5), TERAZ);
        tx.executeWithoutResult(s -> zlecenia.findById(z.getId()).orElseThrow()
                .ustawStatusDemo(StatusZlecenia.PRZYPISANE, TERAZ, null));
        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(ANNA));
        assertThat(statusZBazy(z.getId())).isEqualTo(StatusZlecenia.ANULOWANE);
    }

    @Test
    void b2c08_ka3_od20DniaPrzedPrzyciskNieaktywnyIAnulowanieZablokowane() throws Exception {
        // odbiór jutro (4.12), a jest dokładnie 20:00 dnia poprzedniego
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 4), TERAZ.minus(Duration.ofHours(3)));

        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("disabled>Anuluj zlecenie")))
                .andExpect(content().string(containsString("Anulowanie było możliwe do <span>czwartek, 3 grudnia, 20:00</span>")))
                .andExpect(content().string(not(containsString("data-bs-target=\"#oknoAnulowania\""))));

        // nawet wysłany ręcznie POST nic nie zmienia
        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(ANNA))
                .andExpect(flash().attribute("blad", "Tego zlecenia nie można już anulować."));
        assertThat(statusZBazy(z.getId())).isEqualTo(StatusZlecenia.ZAMOWIONE);
    }

    @Test
    void b2c08_ka4_odebraneNieMaOpcjiAnulowania() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 8), TERAZ);
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            zz.ustawStatusDemo(StatusZlecenia.PRZYPISANE, TERAZ, null);
            zz.ustawStatusDemo(StatusZlecenia.ODEBRANE, TERAZ, null);
        });
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(not(containsString("Anuluj zlecenie</button>"))));
        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(ANNA));
        assertThat(statusZBazy(z.getId())).isEqualTo(StatusZlecenia.ODEBRANE);
    }

    @Test
    void b2c08_ka5_anulowaneWidacNaLiscieZOznaczeniem() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 8), TERAZ);
        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(ANNA));
        mvc.perform(get("/klient/zlecenia").with(ANNA))
                .andExpect(content().string(containsString(z.getNumer())))
                .andExpect(content().string(containsString("Anulowane")));
        assertThat(zlecenia.count()).isEqualTo(1);   // nie usuwamy z bazy
    }

    @Test
    void b2c08_ka6_cudzegoNieDaSieAnulowac() throws Exception {
        Zlecenie z = zlecenieAnny(LocalDate.of(2026, 12, 8), TERAZ);
        mvc.perform(post("/klient/zlecenia/" + z.getId() + "/anuluj").with(csrf()).with(EWA))
                .andExpect(status().isForbidden());
        assertThat(statusZBazy(z.getId())).isEqualTo(StatusZlecenia.ZAMOWIONE);
    }

    @Test
    void ka7_powrotDoPulpituZListyIMenuNaKazdymEkranie() throws Exception {
        String html = mvc.perform(get("/klient/zlecenia").with(ANNA))
                .andReturn().getResponse().getContentAsString();
        // link „wstecz” nad tytułem (fragment wstecz w uklad.html)
        assertThat(html).contains("href=\"/klient\" class=\"link-wstecz\"").contains("<span>Pulpit</span>");
        // link „Pulpit” w menu: prowadzi na "/", które przekierowuje do panelu według roli
        assertThat(html).contains(">Pulpit</a>");
        mvc.perform(get("/").with(ANNA)).andExpect(redirectedUrl("/klient"));
        mvc.perform(get("/").with(user("k@example.com").roles("KURIER"))).andExpect(redirectedUrl("/kurier"));
    }
}
