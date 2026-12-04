package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/** Testy kryteriów US-KUR-01 (lista kursów na dziś). „Dziś” w testach to 3.12.2026. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class KursyKurieraTest {

    static final LocalDate DZIS = LocalDate.of(2026, 12, 3);
    static final RequestPostProcessor MAREK = user("marek@example.com").roles("KURIER");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired TransactionTemplate tx;

    Konto anna, marek, kasia;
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
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        marek = konta.save(new Konto("marek@example.com", "x", "Marek", Rola.KURIER, StalyZegar.TERAZ));
        kasia = konta.save(new Konto("kasia@example.com", "x", "Kasia", Rola.KURIER, StalyZegar.TERAZ));
        strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
    }

    /** Zlecenie przypisane do kuriera, z adresem „Ulica {nr}”, opcjonalnie przesunięte dalej w cyklu. */
    private Zlecenie kurs(Konto kurier, LocalDate dzien, OknoOdbioru okno, String nr, StatusZlecenia... dalej) {
        Zlecenie z = new Zlecenie(anna, strefa, "Ulica " + nr, "80-100", "Gdańsk", "domofon " + nr,
                dzien, okno, 3, null, StalyZegar.TERAZ);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, StalyZegar.TERAZ, null);
        z.przypiszKurieraDemo(kurier);
        for (StatusZlecenia s : dalej) {
            z.ustawStatusDemo(s, StalyZegar.TERAZ, s == StatusZlecenia.NIEODEBRANE ? "brak klienta" : null);
        }
        return zlecenia.save(z);
    }

    private String html() throws Exception {
        return mvc.perform(get("/kurier").with(MAREK)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void ka1_tylkoMojeNaDzisPosortowanePoOknie() throws Exception {
        kurs(marek, DZIS, OknoOdbioru.OKNO_14_16, "C");
        kurs(marek, DZIS, OknoOdbioru.OKNO_08_10, "A");
        kurs(marek, DZIS, OknoOdbioru.OKNO_10_12, "B");
        kurs(marek, DZIS.plusDays(1), OknoOdbioru.OKNO_08_10, "JUTRO");
        kurs(kasia, DZIS, OknoOdbioru.OKNO_08_10, "KASI");

        String html = html();
        assertThat(html).doesNotContain("Ulica JUTRO").doesNotContain("Ulica KASI");
        assertThat(html.indexOf("Ulica A")).isLessThan(html.indexOf("Ulica B"));
        assertThat(html.indexOf("Ulica B")).isLessThan(html.indexOf("Ulica C"));
    }

    @Test
    void ka2_widacOknoAdresUwagiWorkiImieIStatus() throws Exception {
        kurs(marek, DZIS, OknoOdbioru.OKNO_08_10, "A");
        mvc.perform(get("/kurier").with(MAREK))
                .andExpect(content().string(containsString("8:00–10:00")))
                .andExpect(content().string(containsString("Ulica A</span>")))
                .andExpect(content().string(containsString("80-100")))
                .andExpect(content().string(containsString("domofon A")))
                .andExpect(content().string(containsString("worki: <strong>3</strong>")))
                .andExpect(content().string(containsString("klient: <span>Anna</span>")))
                .andExpect(content().string(containsString("Do odbioru")))
                .andExpect(content().string(not(containsString("Przypisane do kuriera"))))
                // RODO: bez e-maila klienta, salda i historii
                .andExpect(content().string(not(containsString("anna@example.com"))))
                .andExpect(content().string(not(containsString("Saldo"))));
    }

    @Test
    void ka3_zakonczoneNaDoleAAnulowaneUkryte() throws Exception {
        kurs(marek, DZIS, OknoOdbioru.OKNO_08_10, "ODEBRANE", StatusZlecenia.ODEBRANE);
        kurs(marek, DZIS, OknoOdbioru.OKNO_10_12, "NIEODEBRANE", StatusZlecenia.NIEODEBRANE);
        kurs(marek, DZIS, OknoOdbioru.OKNO_18_20, "DOZROBIENIA");
        kurs(marek, DZIS, OknoOdbioru.OKNO_12_14, "ANULOWANE", StatusZlecenia.ANULOWANE);

        String html = html();
        // US-B2C-08 KA2: anulowanych kurier nie widzi
        assertThat(html).doesNotContain("Ulica ANULOWANE");
        // do zrobienia (18–20) jest przed zakończonymi z wcześniejszych okien
        assertThat(html.indexOf("Ulica DOZROBIENIA")).isLessThan(html.indexOf("Ulica ODEBRANE"));
        assertThat(html.indexOf("Ulica ODEBRANE")).isLessThan(html.indexOf("Ulica NIEODEBRANE"));
        assertThat(html).contains("Zakończone");
    }

    @Test
    void ka4_brakKursowNaDzis() throws Exception {
        kurs(marek, DZIS.plusDays(1), OknoOdbioru.OKNO_08_10, "JUTRO");
        mvc.perform(get("/kurier").with(MAREK))
                .andExpect(content().string(containsString("Brak kursów na dziś")));
    }

    @Test
    void ka5_kartyZamiastTabeliNaTelefon() throws Exception {
        kurs(marek, DZIS, OknoOdbioru.OKNO_08_10, "A");
        assertThat(html()).contains("name=\"viewport\"").doesNotContain("<table");
    }

    @Test
    void zlecenieAdminaPojawiaSieUKurieraIZnikaPoZmianie() throws Exception {
        // US-ADM-01 KA2 i KA3 domknięte listą kuriera
        Zlecenie z = kurs(marek, DZIS, OknoOdbioru.OKNO_08_10, "A");
        assertThat(html()).contains("Ulica A");
        tx.executeWithoutResult(s -> zlecenia.findById(z.getId()).orElseThrow().przypiszKurieraDemo(kasia));
        assertThat(html()).doesNotContain("Ulica A");
    }

    @Test
    void klientNieWidziPaneluKuriera() throws Exception {
        mvc.perform(get("/kurier").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
    }
}
