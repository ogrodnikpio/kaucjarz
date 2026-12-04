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

import java.time.LocalDate;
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

/** Testy kryteriów US-ADM-01 (przypisywanie zleceń do kurierów). „Teraz”: 3.12.2026, 20:00. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class PrzypisywanieTest {

    static final RequestPostProcessor ADMIN = user("admin@example.com").roles("ADMIN");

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

    private Zlecenie zlecenie(LocalDate dzien) {
        return zlecenia.save(new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                dzien, OknoOdbioru.OKNO_10_12, 2, null, StalyZegar.TERAZ));
    }

    private void ustaw(Long id, StatusZlecenia... statusy) {
        tx.executeWithoutResult(s -> {
            Zlecenie z = zlecenia.findById(id).orElseThrow();
            for (StatusZlecenia st : statusy) {
                z.ustawStatusDemo(st, StalyZegar.TERAZ, st == StatusZlecenia.NIEODEBRANE ? "brak klienta" : null);
            }
        });
    }

    private MockHttpServletRequestBuilder przypisz(Long id, Konto kurier) {
        return post("/admin/zlecenia/" + id + "/przypisz").with(csrf()).with(ADMIN)
                .param("kurierId", String.valueOf(kurier.getId()));
    }

    /** Stan zlecenia z bazy razem z kurierem (w transakcji, bo kurier jest ładowany leniwie). */
    private record Stan(StatusZlecenia status, String kurier, LocalDate dzien, OknoOdbioru okno) { }

    private Stan stan(Long id) {
        return tx.execute(s -> {
            Zlecenie z = zlecenia.findById(id).orElseThrow();
            return new Stan(z.getStatus(), z.getKurier() == null ? null : z.getKurier().getImie(),
                    z.getDataOdbioru(), z.getOkno());
        });
    }

    @Test
    void ka1_listaZamowionychINieodebranychZFiltremPoDniu() throws Exception {
        Zlecenie z4 = zlecenie(LocalDate.of(2026, 12, 4));
        Zlecenie z5 = zlecenie(LocalDate.of(2026, 12, 5));
        Zlecenie nieodebrane = zlecenie(LocalDate.of(2026, 12, 4));
        ustaw(nieodebrane.getId(), StatusZlecenia.PRZYPISANE, StatusZlecenia.NIEODEBRANE);
        Zlecenie anulowane = zlecenie(LocalDate.of(2026, 12, 4));
        ustaw(anulowane.getId(), StatusZlecenia.ANULOWANE);

        mvc.perform(get("/admin/zlecenia").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(z4.getNumer())))
                .andExpect(content().string(containsString(z5.getNumer())))
                .andExpect(content().string(containsString(nieodebrane.getNumer())))
                .andExpect(content().string(containsString("80-100</span> <span>Testowo")))
                .andExpect(content().string(containsString("10:00–12:00")))
                // US-B2C-08 KA2: anulowanych admin nie widzi
                .andExpect(content().string(not(containsString(anulowane.getNumer()))));

        mvc.perform(get("/admin/zlecenia").param("dzien", "2026-12-05").with(ADMIN))
                .andExpect(content().string(containsString(z5.getNumer())))
                .andExpect(content().string(not(containsString(z4.getNumer()))));
    }

    @Test
    void ka2_przypisanieZmieniaStatusNaPrzypisaneIZapisujeKuriera() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 5));
        mvc.perform(przypisz(z.getId(), marek))
                .andExpect(redirectedUrl("/admin/zlecenia"))
                .andExpect(flash().attribute("komunikat", z.getNumer() + ": przypisano do Marek."));
        assertThat(stan(z.getId())).isEqualTo(
                new Stan(StatusZlecenia.PRZYPISANE, "Marek", LocalDate.of(2026, 12, 5), OknoOdbioru.OKNO_10_12));
        // klient widzi krok „Przypisane do kuriera” z datą
        tx.executeWithoutResult(s -> assertThat(zlecenia.findById(z.getId()).orElseThrow()
                .kiedyStatus(StatusZlecenia.PRZYPISANE)).contains(StalyZegar.TERAZ));
    }

    @Test
    void ka3_zmianaKurieraPrzypisanegoZlecenia() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 5));
        mvc.perform(przypisz(z.getId(), marek));
        mvc.perform(przypisz(z.getId(), kasia));
        assertThat(stan(z.getId()).kurier()).isEqualTo("Kasia");
        assertThat(stan(z.getId()).status()).isEqualTo(StatusZlecenia.PRZYPISANE);
        // zmiana kuriera nie dubluje kroku w historii
        tx.executeWithoutResult(s -> assertThat(zlecenia.findById(z.getId()).orElseThrow().getHistoria())
                .extracting(ZmianaStatusu::getStatus)
                .containsExactly(StatusZlecenia.ZAMOWIONE, StatusZlecenia.PRZYPISANE));
    }

    @Test
    void ka4_nieodebraneWracaDoPrzypisanegoZNowymTerminem() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 4));
        ustaw(z.getId(), StatusZlecenia.PRZYPISANE, StatusZlecenia.NIEODEBRANE);

        // bez nowego terminu się nie da
        mvc.perform(przypisz(z.getId(), kasia))
                .andExpect(flash().attribute("blad",
                        "Zlecenie nr " + z.getId() + ": Podaj nowy dzień (od jutra do 7 dni naprzód) i okno odbioru"));
        assertThat(stan(z.getId()).status()).isEqualTo(StatusZlecenia.NIEODEBRANE);

        mvc.perform(przypisz(z.getId(), kasia).param("nowaData", "2026-12-07").param("noweOkno", "OKNO_14_16"));
        assertThat(stan(z.getId())).isEqualTo(
                new Stan(StatusZlecenia.PRZYPISANE, "Kasia", LocalDate.of(2026, 12, 7), OknoOdbioru.OKNO_14_16));

        // klient widzi nowy termin w szczegółach (US-B2C-04)
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(user("anna@example.com").roles("KLIENT")))
                .andExpect(content().string(containsString("poniedziałek, 7 grudnia 2026")))
                .andExpect(content().string(containsString("14:00–16:00")));
    }

    @Test
    void ka5_odebranegoNieMoznaPrzypisacInnemuKurierowi() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 4));
        mvc.perform(przypisz(z.getId(), marek));
        ustaw(z.getId(), StatusZlecenia.ODEBRANE);

        mvc.perform(przypisz(z.getId(), kasia))
                .andExpect(flash().attributeExists("blad"));
        assertThat(stan(z.getId()).kurier()).isEqualTo("Marek");
    }

    @Test
    void anulowanegoNieMoznaPrzypisac() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 6));
        ustaw(z.getId(), StatusZlecenia.ANULOWANE);
        mvc.perform(przypisz(z.getId(), marek)).andExpect(flash().attributeExists("blad"));
        assertThat(stan(z.getId()).status()).isEqualTo(StatusZlecenia.ANULOWANE);
    }

    @Test
    void niemoznaPrzypisacKlientaJakoKuriera() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 6));
        mvc.perform(przypisz(z.getId(), anna))
                .andExpect(flash().attribute("blad", "Zlecenie nr " + z.getId() + ": Wybierz kuriera z listy"));
        assertThat(stan(z.getId()).status()).isEqualTo(StatusZlecenia.ZAMOWIONE);
    }

    @Test
    void tylkoAdminPrzypisuje() throws Exception {
        Zlecenie z = zlecenie(LocalDate.of(2026, 12, 6));
        mvc.perform(get("/admin/zlecenia").with(user("m@example.com").roles("KURIER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/zlecenia/" + z.getId() + "/przypisz").with(csrf())
                        .with(user("anna@example.com").roles("KLIENT")).param("kurierId", marek.getId().toString()))
                .andExpect(status().isForbidden());
        assertThat(stan(z.getId()).status()).isEqualTo(StatusZlecenia.ZAMOWIONE);
    }
}
