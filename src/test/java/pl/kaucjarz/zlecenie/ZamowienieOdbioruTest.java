package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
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
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;

/**
 * Testy kryteriów US-B2C-02 (zamówienie odbioru).
 * „Teraz” to czwartek 3.12.2026, 20:00, więc dozwolone dni to 4.12–10.12.2026.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class ZamowienieOdbioruTest {

    static final RequestPostProcessor ANNA = user("anna@example.com").roles("KLIENT");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();     // worki wskazują na zlecenia, więc najpierw one
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        konta.save(new Konto("ewa@example.com", "x", "Ewa", Rola.KLIENT, StalyZegar.TERAZ));
        strefy.save(new Strefa("Testowo Górne", Set.of("80-100")));
        Strefa wylaczona = new Strefa("Testowo Wyłączone", Set.of("80-900"));
        wylaczona.wylacz();
        strefy.save(wylaczona);
    }

    /**
     * Poprawny formularz. Argumenty nadpisują wybrane pola, np. zamowienie("liczbaWorkow", "6").
     * (MockMvc.param() dopisuje wartość zamiast ją zastąpić, dlatego budujemy mapę.)
     */
    private MockHttpServletRequestBuilder zamowienie(String... nadpisania) {
        java.util.Map<String, String> pola = new java.util.LinkedHashMap<>();
        pola.put("ulica", "Grunwaldzka 10/4");
        pola.put("kodPocztowy", "80-100");
        pola.put("miasto", "Gdańsk");
        pola.put("uwagiDlaKuriera", "3 piętro");
        pola.put("dataOdbioru", "2026-12-04");
        pola.put("okno", "OKNO_08_10");
        pola.put("liczbaWorkow", "2");
        pola.put("szacowanaLiczbaOpakowan", "120");
        pola.put("workiPrzygotowane", "true");
        for (int i = 0; i < nadpisania.length; i += 2) {
            pola.put(nadpisania[i], nadpisania[i + 1]);
        }
        MockHttpServletRequestBuilder req = post("/klient/zamowienie").with(csrf()).with(ANNA);
        pola.forEach(req::param);
        return req;
    }

    @Test
    void ka1_formularzMaWszystkiePolaILinkDoInstrukcji() throws Exception {
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"ulica\"")))
                .andExpect(content().string(containsString("name=\"kodPocztowy\"")))
                .andExpect(content().string(containsString("name=\"miasto\"")))
                .andExpect(content().string(containsString("name=\"uwagiDlaKuriera\"")))
                .andExpect(content().string(containsString("name=\"dataOdbioru\"")))
                .andExpect(content().string(containsString("name=\"okno\"")))
                .andExpect(content().string(containsString("name=\"liczbaWorkow\"")))
                .andExpect(content().string(containsString("name=\"szacowanaLiczbaOpakowan\"")))
                .andExpect(content().string(containsString("name=\"workiPrzygotowane\"")))
                .andExpect(content().string(containsString("href=\"/jak-przygotowac-worek\"")))
                // KA7: powrót do „Moje zlecenia”
                .andExpect(content().string(containsString("href=\"/klient/zlecenia\"")));
    }

    @Test
    void ka1_kodZeSprawdzeniaStrefyJestWpisanyWFormularz() throws Exception {
        mvc.perform(get("/klient/zamowienie").param("kod", "80-100").with(ANNA))
                .andExpect(content().string(containsString("value=\"80-100\"")));
    }

    @Test
    void ka2_poprawneZamowienieZapisujeZamowioneIPokazujePotwierdzenie() throws Exception {
        String adres = mvc.perform(zamowienie())
                .andExpect(redirectedUrlPattern("/klient/zlecenia/*/potwierdzenie"))
                .andReturn().getResponse().getRedirectedUrl();

        assertThat(zlecenia.count()).isEqualTo(1);
        Zlecenie z = zlecenia.findAll().getFirst();
        assertThat(z.getStatus()).isEqualTo(StatusZlecenia.ZAMOWIONE);
        assertThat(zlecenia.findByIdAndKlientEmail(z.getId(), "anna@example.com")).isPresent();
        assertThat(z.getStrefa().getId()).isEqualTo(strefy.findAll().stream()
                .filter(st -> st.getNazwa().equals("Testowo Górne")).findFirst().orElseThrow().getId());
        assertThat(z.getZamowionoAt()).isEqualTo(StalyZegar.TERAZ);

        mvc.perform(get(adres).with(ANNA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(z.getNumer())))
                .andExpect(content().string(containsString("piątek, 4 grudnia 2026")))
                .andExpect(content().string(containsString("8:00–10:00")))
                .andExpect(content().string(containsString("Zamówione")));
    }

    @Test
    void ka2_z6_zamowienieNadajeKodyWorkowIPokazujeJeWPotwierdzeniu() throws Exception {
        String adres = mvc.perform(zamowienie("liczbaWorkow", "3"))
                .andReturn().getResponse().getRedirectedUrl();
        Zlecenie z = zlecenia.findAll().getFirst();
        assertThat(worki.findByZlecenieIdOrderByKod(z.getId())).extracting(Worek::getKod)
                .containsExactly("KW-100001", "KW-100002", "KW-100003");
        mvc.perform(get(adres).with(ANNA))
                .andExpect(content().string(containsString("Wypisz te kody na workach")))
                .andExpect(content().string(containsString(">KW-100003</code>")));
        // kolejne zamówienie dostaje kolejne kody, bez powtórzeń
        mvc.perform(zamowienie("liczbaWorkow", "1"));
        assertThat(worki.findAll()).extracting(Worek::getKod).contains("KW-100004").doesNotHaveDuplicates();
    }

    @Test
    void ka3_formularzProponujeTylkoJutroDo7DniNaprzod() throws Exception {
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(model().attribute("dni", java.util.stream.Stream
                        .iterate(java.time.LocalDate.of(2026, 12, 4), d -> d.plusDays(1)).limit(7).toList()))
                .andExpect(content().string(containsString("18:00–20:00")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("2026-12-03\""))));
    }

    @Test
    void ka3_dzienDzisiejszyIDalszyNiz7DniSaOdrzucane() throws Exception {
        mvc.perform(zamowienie("dataOdbioru", "2026-12-03"))
                .andExpect(model().attributeHasFieldErrors("formularz", "dataOdbioru"));
        mvc.perform(zamowienie("dataOdbioru", "2026-12-11"))
                .andExpect(model().attributeHasFieldErrors("formularz", "dataOdbioru"));
        assertThat(zlecenia.count()).isZero();

        // ostatni dozwolony dzień przechodzi
        mvc.perform(zamowienie("dataOdbioru", "2026-12-10"))
                .andExpect(status().is3xxRedirection());
        assertThat(zlecenia.count()).isEqualTo(1);
    }

    @Test
    void ka3_oknoSpozaListyJestOdrzucane() throws Exception {
        mvc.perform(zamowienie("okno", "OKNO_20_22"))
                .andExpect(model().attributeHasFieldErrors("formularz", "okno"));
        assertThat(zlecenia.count()).isZero();
    }

    @Test
    void ka4_liczbaWorkowSpoza1do5() throws Exception {
        for (String zla : new String[] {"0", "6", "-1", "abc"}) {
            mvc.perform(zamowienie("liczbaWorkow", zla))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeHasFieldErrors("formularz", "liczbaWorkow"));
        }
        assertThat(zlecenia.count()).isZero();
    }

    @Test
    void ka5_brakPotwierdzeniaInstrukcji() throws Exception {
        mvc.perform(zamowienie("workiPrzygotowane", "false"))
                .andExpect(model().attributeHasFieldErrors("formularz", "workiPrzygotowane"))
                .andExpect(content().string(containsString("Potwierdź, że worki są przygotowane zgodnie z instrukcją")));
        assertThat(zlecenia.count()).isZero();
    }

    @Test
    void ka6_kodPozaStrefaIWylaczonaStrefa() throws Exception {
        for (String kod : new String[] {"00-001", "80-900"}) {
            mvc.perform(zamowienie("kodPocztowy", kod))
                    .andExpect(model().attributeHasFieldErrors("formularz", "kodPocztowy"))
                    .andExpect(content().string(containsString("Jeszcze tu nie działamy")))
                    .andExpect(content().string(containsString("Testowo Górne")));
        }
        assertThat(zlecenia.count()).isZero();
    }

    @Test
    void zlyFormatKodu() throws Exception {
        mvc.perform(zamowienie("kodPocztowy", "80100"))
                .andExpect(content().string(containsString("Kod pocztowy w formacie NN-NNN")));
        assertThat(zlecenia.count()).isZero();
    }

    @Test
    void szacowanaLiczbaJestOpcjonalna() throws Exception {
        mvc.perform(zamowienie("szacowanaLiczbaOpakowan", ""))
                .andExpect(status().is3xxRedirection());
        assertThat(zlecenia.findAll().getFirst().getSzacowanaLiczbaOpakowan()).isNull();
    }

    @Test
    void cudzegoPotwierdzeniaNieWidac() throws Exception {
        String adres = mvc.perform(zamowienie()).andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(adres).with(user("ewa@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void kurierNieZamawia() throws Exception {
        mvc.perform(get("/klient/zamowienie").with(user("kurier@example.com").roles("KURIER")))
                .andExpect(status().isForbidden());
    }
}
