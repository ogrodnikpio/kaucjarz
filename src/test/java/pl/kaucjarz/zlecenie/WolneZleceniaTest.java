package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.WolneZleceniaService.Filtr;

/**
 * Testy kryteriów US-KUR-05 (wolne zlecenia: kurier sam bierze zlecenie).
 * „Teraz” w testach to czwartek 3.12.2026, 20:00, więc dzisiejsze okna już się skończyły,
 * a z jutrzejszych zleceń nie można już zrezygnować (granica 20:00 dnia przed, Z-9).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class WolneZleceniaTest {

    static final LocalDate DZIS = LocalDate.of(2026, 12, 3);
    static final RequestPostProcessor MAREK = user("marek@example.com").roles("KURIER");
    static final RequestPostProcessor KASIA = user("kasia@example.com").roles("KURIER");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired WolneZleceniaService wolne;
    @Autowired PrzypisywanieService przypisywanie;
    @Autowired TransactionTemplate tx;

    Konto anna, marek, kasia;
    Strefa wrzeszcz, oliwa;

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
        kasia = konta.save(new Konto("kasia@example.com", "x", "Kasia", Rola.KURIER, StalyZegar.TERAZ));
        wrzeszcz = strefy.save(new Strefa("Wrzeszcz", Set.of("80-233")));
        oliwa = strefy.save(new Strefa("Oliwa", Set.of("80-309")));
    }

    /** Wolne zlecenie (ZAMOWIONE bez kuriera) z ulicą „Ulica {nr}”. */
    private Zlecenie wolneZlecenie(Strefa s, LocalDate dzien, OknoOdbioru okno, String nr) {
        String kod = s == wrzeszcz ? "80-233" : "80-309";
        return zlecenia.save(new Zlecenie(anna, s, "Ulica " + nr, kod, "Gdańsk", "uwagi " + nr,
                dzien, okno, 2, 80, StalyZegar.TERAZ));
    }

    private Zlecenie przypisane(Konto kurier, LocalDate dzien, String nr) {
        Zlecenie z = wolneZlecenie(wrzeszcz, dzien, OknoOdbioru.OKNO_10_12, nr);
        tx.executeWithoutResult(t -> przypisywanie.przypisz(z.getId(), kurier.getId(), null, null));
        return z;
    }

    private Zlecenie zBazy(Zlecenie z) {
        return tx.execute(t -> {
            Zlecenie x = zlecenia.findById(z.getId()).orElseThrow();
            x.getHistoria().size();                       // dociągamy historię w transakcji
            if (x.getKurier() != null) x.getKurier().getEmail();
            return x;
        });
    }

    private String strona(String adres) throws Exception {
        return mvc.perform(get(adres).with(MAREK)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void ka1_wszystkieWolneBezAdresuIKlientaPosortowane() throws Exception {
        Zlecenie pozniej = wolneZlecenie(oliwa, DZIS.plusDays(3), OknoOdbioru.OKNO_08_10, "POZNIEJ");
        Zlecenie jutroPozno = wolneZlecenie(wrzeszcz, DZIS.plusDays(1), OknoOdbioru.OKNO_16_18, "JUTRO2");
        Zlecenie jutroRano = wolneZlecenie(oliwa, DZIS.plusDays(1), OknoOdbioru.OKNO_08_10, "JUTRO1");
        wolneZlecenie(wrzeszcz, DZIS, OknoOdbioru.OKNO_18_20, "DZIS");      // okno skończyło się o 20:00
        przypisane(kasia, DZIS.plusDays(2), "KASI");                        // ma już kuriera
        Zlecenie nieodebrane = wolneZlecenie(wrzeszcz, DZIS.plusDays(1), OknoOdbioru.OKNO_12_14, "NIEOD");
        tx.executeWithoutResult(t -> zlecenia.findById(nieodebrane.getId()).orElseThrow()
                .ustawStatusDemo(StatusZlecenia.NIEODEBRANE, StalyZegar.TERAZ, "brak klienta"));
        Zlecenie anulowane = wolneZlecenie(wrzeszcz, DZIS.plusDays(1), OknoOdbioru.OKNO_14_16, "ANUL");
        tx.executeWithoutResult(t -> zlecenia.findById(anulowane.getId()).orElseThrow()
                .ustawStatusDemo(StatusZlecenia.ANULOWANE, StalyZegar.TERAZ, null));

        assertThat(wolne.wolne(Filtr.BRAK)).extracting(Zlecenie::getId)
                .containsExactly(jutroRano.getId(), jutroPozno.getId(), pozniej.getId());

        String html = strona("/kurier/wolne");
        assertThat(html).contains(jutroRano.getNumer(), jutroPozno.getNumer(), pozniej.getNumer())
                .contains("Oliwa", "80-309", "worki: <strong>2</strong>", "ok. <span>80</span> opakowań")
                // RODO: bez ulicy, uwag i imienia klienta przed wzięciem
                .doesNotContain("Ulica ").doesNotContain("uwagi ").doesNotContain("Anna")
                .contains("Biorę");
        assertThat(html.indexOf(jutroRano.getNumer())).isLessThan(html.indexOf(jutroPozno.getNumer()));
        assertThat(html.indexOf(jutroPozno.getNumer())).isLessThan(html.indexOf(pozniej.getNumer()));
    }

    @Test
    void ka2_filtryPoDniuStrefieIOknie() throws Exception {
        Zlecenie a = wolneZlecenie(oliwa, DZIS.plusDays(1), OknoOdbioru.OKNO_08_10, "A");
        Zlecenie b = wolneZlecenie(wrzeszcz, DZIS.plusDays(1), OknoOdbioru.OKNO_12_14, "B");
        Zlecenie c = wolneZlecenie(wrzeszcz, DZIS.plusDays(2), OknoOdbioru.OKNO_12_14, "C");

        assertThat(wolne.wolne(new Filtr(DZIS.plusDays(1), null, null))).extracting(Zlecenie::getId)
                .containsExactly(a.getId(), b.getId());
        assertThat(wolne.wolne(new Filtr(null, wrzeszcz.getId(), null))).extracting(Zlecenie::getId)
                .containsExactly(b.getId(), c.getId());
        assertThat(wolne.wolne(new Filtr(null, null, OknoOdbioru.OKNO_12_14))).extracting(Zlecenie::getId)
                .containsExactly(b.getId(), c.getId());
        assertThat(wolne.wolne(new Filtr(DZIS.plusDays(2), wrzeszcz.getId(), OknoOdbioru.OKNO_12_14)))
                .extracting(Zlecenie::getId).containsExactly(c.getId());

        String html = strona("/kurier/wolne?dzien=" + DZIS.plusDays(2) + "&strefaId=" + oliwa.getId());
        assertThat(html).contains("Brak wolnych zleceń").contains("Wyczyść")
                .doesNotContain(a.getNumer() + "</span>");
        assertThat(strona("/kurier/wolne?strefaId=" + oliwa.getId()))
                .contains(a.getNumer()).doesNotContain(b.getNumer());
    }

    @Test
    void ka3_bioreZlecenieIWidzeAdres() throws Exception {
        Zlecenie z = wolneZlecenie(oliwa, DZIS.plusDays(2), OknoOdbioru.OKNO_10_12, "A");

        mvc.perform(post("/kurier/wolne/" + z.getId() + "/wez").with(csrf()).with(MAREK)
                        .param("strefaId", String.valueOf(oliwa.getId())).param("dzien", "").param("okno", ""))
                .andExpect(redirectedUrl("/kurier/wolne?strefaId=" + oliwa.getId()))
                .andExpect(flash().attribute("komunikat", containsString("Ulica A, 80-309 Gdańsk")));

        Zlecenie po = zBazy(z);
        assertThat(po.getStatus()).isEqualTo(StatusZlecenia.PRZYPISANE);
        assertThat(po.getKurier().getEmail()).isEqualTo("marek@example.com");
        assertThat(po.getHistoria()).extracting(ZmianaStatusu::getStatus)
                .containsExactly(StatusZlecenia.ZAMOWIONE, StatusZlecenia.PRZYPISANE);
        assertThat(wolne.wolne(Filtr.BRAK)).isEmpty();
        // admin widzi je w sekcji „Przypisane” (US-ADM-01)
        assertThat(zlecenia.dlaAdmina(List.of(StatusZlecenia.PRZYPISANE), null))
                .extracting(Zlecenie::getId).containsExactly(z.getId());
    }

    @Test
    void ka4_drugiKurierPrzegrywaPoKolei() throws Exception {
        Zlecenie z = wolneZlecenie(oliwa, DZIS.plusDays(2), OknoOdbioru.OKNO_10_12, "A");
        mvc.perform(post("/kurier/wolne/" + z.getId() + "/wez").with(csrf()).with(MAREK));
        mvc.perform(post("/kurier/wolne/" + z.getId() + "/wez").with(csrf()).with(KASIA))
                .andExpect(redirectedUrl("/kurier/wolne"))
                .andExpect(flash().attribute("blad", WolneZleceniaService.KTOS_BYL_SZYBSZY));
        Zlecenie po = zBazy(z);
        assertThat(po.getKurier().getEmail()).isEqualTo("marek@example.com");
        assertThat(po.getHistoria()).hasSize(2);
    }

    @Test
    void ka4_dwochKurierowNaRazWygrywaJeden() throws Exception {
        for (int proba = 0; proba < 5; proba++) {
            Zlecenie z = wolneZlecenie(oliwa, DZIS.plusDays(2), OknoOdbioru.OKNO_10_12, "R" + proba);
            CountDownLatch start = new CountDownLatch(1);
            ExecutorService pula = Executors.newFixedThreadPool(2);
            List<Future<String>> wyniki = new ArrayList<>();
            for (String email : List.of("marek@example.com", "kasia@example.com")) {
                Callable<String> zadanie = () -> {
                    start.await();
                    try {
                        wolne.wez(z.getId(), email);
                        return "OK";
                    } catch (IllegalStateException e) {
                        return e.getMessage();
                    }
                };
                wyniki.add(pula.submit(zadanie));
            }
            start.countDown();
            List<String> odp = new ArrayList<>();
            for (Future<String> f : wyniki) odp.add(f.get());
            pula.shutdown();

            assertThat(odp).containsExactlyInAnyOrder("OK", WolneZleceniaService.KTOS_BYL_SZYBSZY);
            assertThat(zBazy(z).getHistoria()).extracting(ZmianaStatusu::getStatus)
                    .containsExactly(StatusZlecenia.ZAMOWIONE, StatusZlecenia.PRZYPISANE);
        }
    }

    @Test
    void ka5_nieaktywnyKurierNieBierzeIAdminGoNiePrzypisze() {
        Konto nowy = konta.save(Konto.kandydatNaKuriera("nowy@example.com", "x", "Nowy", java.util.List.of("Oliwa"), StalyZegar.TERAZ));
        Zlecenie z = wolneZlecenie(oliwa, DZIS.plusDays(2), OknoOdbioru.OKNO_10_12, "A");

        assertThatThrownBy(() -> wolne.wez(z.getId(), "nowy@example.com"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> przypisywanie.przypisz(z.getId(), nowy.getId(), null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(zBazy(z).isWolne()).isTrue();
    }

    @Test
    void ka6_mojeKursyNaKolejneDniZAdresem() throws Exception {
        przypisane(marek, DZIS.plusDays(2), "MOJE");
        przypisane(marek, DZIS, "DZISIEJSZE");          // dzisiejsze są w „Moje kursy”
        przypisane(kasia, DZIS.plusDays(2), "KASI");

        String html = strona("/kurier/wolne");
        assertThat(html).contains("Moje kursy na kolejne dni", "Ulica MOJE", "klient: <span>Anna</span>")
                .doesNotContain("Ulica DZISIEJSZE").doesNotContain("Ulica KASI");
    }

    @Test
    void ka7_rezygnacjaPrzedTerminemWracaNaListe() throws Exception {
        Zlecenie z = przypisane(marek, DZIS.plusDays(2), "A");   // termin: 4.12, 20:00
        assertThat(strona("/kurier/wolne")).contains("Rezygnuję");

        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/rezygnuj").with(csrf()).with(MAREK))
                .andExpect(redirectedUrl("/kurier/wolne"))
                .andExpect(flash().attribute("komunikat", containsString("wróciło na listę wolnych")));

        Zlecenie po = zBazy(z);
        assertThat(po.isWolne()).isTrue();
        assertThat(po.getKurier()).isNull();
        // klient dalej widzi pierwotną datę zamówienia
        assertThat(po.kiedyStatus(StatusZlecenia.ZAMOWIONE)).contains(po.getZamowionoAt());
        assertThat(wolne.wolne(Filtr.BRAK)).extracting(Zlecenie::getId).containsExactly(z.getId());
    }

    @Test
    void ka7_poTerminieNieMoznaZrezygnowac() throws Exception {
        Zlecenie z = przypisane(marek, DZIS.plusDays(1), "A");   // termin minął dziś o 20:00
        assertThat(strona("/kurier/wolne")).contains("Termin rezygnacji minął").doesNotContain("Rezygnuję</button>");

        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/rezygnuj").with(csrf()).with(MAREK))
                .andExpect(flash().attribute("blad", containsString("nie można już zrezygnować")));
        assertThat(zBazy(z).getStatus()).isEqualTo(StatusZlecenia.PRZYPISANE);
    }

    @Test
    void ka8_cudzegoZleceniaNieMoznaOddac() throws Exception {
        Zlecenie z = przypisane(kasia, DZIS.plusDays(2), "A");
        mvc.perform(post("/kurier/zlecenia/" + z.getId() + "/rezygnuj").with(csrf()).with(MAREK))
                .andExpect(status().isForbidden());
        assertThat(zBazy(z).getKurier().getEmail()).isEqualTo("kasia@example.com");
    }

    @Test
    void panelKurieraPokazujeLicznikWolnych() throws Exception {
        wolneZlecenie(oliwa, DZIS.plusDays(1), OknoOdbioru.OKNO_08_10, "A");
        wolneZlecenie(oliwa, DZIS.plusDays(2), OknoOdbioru.OKNO_08_10, "B");
        mvc.perform(get("/kurier").with(MAREK))
                .andExpect(content().string(containsString("Wolne zlecenia")))
                .andExpect(content().string(containsString("Do wzięcia: <strong>2</strong>")));
    }

    @Test
    void klientNieWidziWolnychZlecen() throws Exception {
        mvc.perform(get("/kurier/wolne").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
    }
}
