package pl.kaucjarz.zlecenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;

/**
 * Testy kryteriów US-B2C-10 (zapamiętany adres odbioru).
 * „Teraz” to czwartek 3.12.2026, 20:00, więc 4.12.2026 to dozwolony dzień odbioru.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class ZapamietanyAdresTest {

    static final String ANNA_EMAIL = "anna@example.com";
    static final RequestPostProcessor ANNA = user(ANNA_EMAIL).roles("KLIENT");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        konta.save(new Konto(ANNA_EMAIL, "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        strefy.save(new Strefa("Testowo Górne", Set.of("80-100", "80-101")));
    }

    private MockHttpServletRequestBuilder zamowienie(String... nadpisania) {
        java.util.Map<String, String> pola = new java.util.LinkedHashMap<>();
        pola.put("ulica", "Grunwaldzka 10/4");
        pola.put("kodPocztowy", "80-100");
        pola.put("miasto", "Gdańsk");
        pola.put("uwagiDlaKuriera", "domofon 14");
        pola.put("dataOdbioru", "2026-12-04");
        pola.put("okno", "OKNO_08_10");
        pola.put("liczbaWorkow", "1");
        pola.put("workiPrzygotowane", "true");
        pola.put("zapamietajAdres", "true");
        for (int i = 0; i < nadpisania.length; i += 2) {
            pola.put(nadpisania[i], nadpisania[i + 1]);
        }
        MockHttpServletRequestBuilder req = post("/klient/zamowienie").with(csrf()).with(ANNA);
        pola.forEach(req::param);
        return req;
    }

    private Konto anna() {
        return konta.findByEmail(ANNA_EMAIL).orElseThrow();
    }

    @Test
    void ka1_checkboxJestDomyslnieZaznaczonyAPoZamowieniuAdresJestWKoncie() throws Exception {
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(model().attribute("formularz",
                        org.hamcrest.Matchers.hasProperty("zapamietajAdres", org.hamcrest.Matchers.is(true))))
                .andExpect(content().string(containsString("Zapamiętaj ten adres na następne zamówienia")));

        mvc.perform(zamowienie()).andExpect(status().is3xxRedirection());

        Konto k = anna();
        assertThat(k.getAdresUlica()).isEqualTo("Grunwaldzka 10/4");
        assertThat(k.getAdresKodPocztowy()).isEqualTo("80-100");
        assertThat(k.getAdresMiasto()).isEqualTo("Gdańsk");
        assertThat(k.getAdresUwagi()).isEqualTo("domofon 14");
    }

    @Test
    void ka1_noweZamowienieZastepujeZapisanyAdresAleNieZmieniaStarychZlecen() throws Exception {
        mvc.perform(zamowienie());
        mvc.perform(zamowienie("ulica", "Kołobrzeska 5", "kodPocztowy", "80-101", "uwagiDlaKuriera", ""));

        Konto k = anna();
        assertThat(k.getAdresUlica()).isEqualTo("Kołobrzeska 5");
        assertThat(k.getAdresKodPocztowy()).isEqualTo("80-101");
        assertThat(k.getAdresUwagi()).isNull();
        assertThat(zlecenia.findAll()).extracting(Zlecenie::getUlica)
                .containsExactlyInAnyOrder("Grunwaldzka 10/4", "Kołobrzeska 5");
    }

    @Test
    void ka2_formularzJestUzupelnionyZapisanymAdresem() throws Exception {
        mvc.perform(zamowienie());
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(content().string(containsString("value=\"Grunwaldzka 10/4\"")))
                .andExpect(content().string(containsString("value=\"80-100\"")))
                .andExpect(content().string(containsString("value=\"domofon 14\"")))
                .andExpect(content().string(containsString("Wpisaliśmy Twój zapisany adres")))
                .andExpect(content().string(containsString("Usuń zapisany adres")));
    }

    @Test
    void ka2_bezZapisanegoAdresuFormularzJestPustyIBezPrzyciskuUsun() throws Exception {
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(content().string(not(containsString("Wpisaliśmy Twój zapisany adres"))))
                .andExpect(content().string(not(containsString("Usuń zapisany adres"))));
    }

    @Test
    void ka3_bezZaznaczeniaZapisanyAdresSieNieZmienia() throws Exception {
        mvc.perform(zamowienie());
        // checkbox odznaczony: przeglądarka nie wysyła pola, Spring dostaje tylko znacznik _zapamietajAdres
        mvc.perform(zamowienie("zapamietajAdres", "false", "ulica", "Opata Rybińskiego 1", "kodPocztowy", "80-101"))
                .andExpect(status().is3xxRedirection());

        assertThat(anna().getAdresUlica()).isEqualTo("Grunwaldzka 10/4");
        assertThat(zlecenia.count()).isEqualTo(2);
    }

    @Test
    void ka3_bezZaznaczeniaIBezZapisanegoAdresuNicNieJestZapisywane() throws Exception {
        mvc.perform(zamowienie("zapamietajAdres", "false"));
        assertThat(anna().maZapisanyAdres()).isFalse();
    }

    @Test
    void ka4_nieudaneZamowienieNieZapisujeAdresu() throws Exception {
        mvc.perform(zamowienie("kodPocztowy", "00-001"))
                .andExpect(model().attributeHasFieldErrors("formularz", "kodPocztowy"));
        mvc.perform(zamowienie("workiPrzygotowane", "false"))
                .andExpect(model().attributeHasFieldErrors("formularz", "workiPrzygotowane"));
        assertThat(anna().maZapisanyAdres()).isFalse();
    }

    @Test
    void ka5_zapisanyAdresPozaStrefaPokazujeOstrzezenieIBlokujeZamowienie() throws Exception {
        mvc.perform(zamowienie());
        Strefa s = strefy.findAll().getFirst();
        s.wylacz();
        strefy.save(s);

        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(content().string(containsString("Ten adres jest poza strefą obsługi")))
                .andExpect(content().string(containsString("Jeszcze tu nie działamy")));
        mvc.perform(zamowienie())
                .andExpect(model().attributeHasFieldErrors("formularz", "kodPocztowy"));
        assertThat(zlecenia.count()).isEqualTo(1);
    }

    @Test
    void ka5_adresWStrefieNieMaOstrzezenia() throws Exception {
        mvc.perform(zamowienie());
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(content().string(not(containsString("Ten adres jest poza strefą obsługi"))));
    }

    @Test
    void ka6_usuniecieAdresuCzysciKontoIFormularz() throws Exception {
        mvc.perform(zamowienie());
        mvc.perform(post("/klient/adres/usun").with(csrf()).with(ANNA))
                .andExpect(redirectedUrl("/klient/zamowienie"));

        assertThat(anna().maZapisanyAdres()).isFalse();
        assertThat(anna().getAdresKodPocztowy()).isNull();
        mvc.perform(get("/klient/zamowienie").with(ANNA))
                .andExpect(content().string(not(containsString("value=\"Grunwaldzka 10/4\""))));
        // złożone zlecenie zachowuje swój adres
        assertThat(zlecenia.findAll().getFirst().getUlica()).isEqualTo("Grunwaldzka 10/4");
    }

    @Test
    void ka7_innyKodZeSprawdzeniaStrefyNieMieszaSieZZapisanymAdresem() throws Exception {
        mvc.perform(zamowienie());
        mvc.perform(get("/klient/zamowienie").param("kod", "80-101").with(ANNA))
                .andExpect(content().string(containsString("value=\"80-101\"")))
                .andExpect(content().string(not(containsString("value=\"Grunwaldzka 10/4\""))));
        // ten sam kod co zapisany: formularz z pełnym adresem
        mvc.perform(get("/klient/zamowienie").param("kod", "80-100").with(ANNA))
                .andExpect(content().string(containsString("value=\"Grunwaldzka 10/4\"")));
    }

    @Test
    void kurierNieUsuwaAdresu() throws Exception {
        mvc.perform(post("/klient/adres/usun").with(csrf()).with(user("kurier@example.com").roles("KURIER")))
                .andExpect(status().isForbidden());
    }
}
