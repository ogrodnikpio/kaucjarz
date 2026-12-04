package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy konta firmowego B2B (US-B2B-01): rejestracja firmy, walidacja NIP,
 * wyświetlanie danych na pulpicie oraz edycja danych do faktury.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class KontoFirmoweTest {

    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired KontoRepository konta;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void wyczyscBaze() {
        operacjeKuriera.deleteAll();
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        konta.deleteAll();
    }

    private MockHttpServletRequestBuilder rejestracjaFirmy(String email, String haslo, String imie,
                                                           String nazwaFirmy, String nip, String adresFaktury,
                                                           boolean zgoda) {
        MockHttpServletRequestBuilder req = post("/rejestracja-firmy").with(csrf())
                .param("email", email)
                .param("haslo", haslo)
                .param("imie", imie)
                .param("nazwaFirmy", nazwaFirmy)
                .param("nip", nip)
                .param("adresFaktury", adresFaktury);
        if (zgoda) {
            req.param("zgodaPolityka", "true");
        }
        return req;
    }

    @Test
    void ka1_rejestracjaFirmyTworzyKontoLogujeIPokazujeDaneNaPulpicie() throws Exception {
        mvc.perform(rejestracjaFirmy(
                        "Biuro@Fala.pl ", "tajnehaslo", "Kamil",
                        "Kawiarnia Fala Sp. z o.o.", "583-000-11-22",
                        "ul. Grunwaldzka 100, 80-244 Gdańsk", true))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/klient"))
                .andExpect(authenticated().withUsername("biuro@fala.pl").withRoles("KLIENT"));

        Konto konto = konta.findByEmail("biuro@fala.pl").orElseThrow();
        assertThat(konto.isFirmowe()).isTrue();
        assertThat(konto.getNazwaFirmy()).isEqualTo("Kawiarnia Fala Sp. z o.o.");
        assertThat(konto.getNip()).isEqualTo("5830001122");
        assertThat(konto.getNipSformatowany()).isEqualTo("583-000-11-22");
        assertThat(konto.getAdresFaktury()).isEqualTo("ul. Grunwaldzka 100, 80-244 Gdańsk");
        assertThat(konto.getZgodaPolitykaAt()).isEqualTo(TERAZ);

        mvc.perform(get("/klient").with(user("biuro@fala.pl").roles("KLIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Konto firmowe")))
                .andExpect(content().string(containsString("Kawiarnia Fala Sp. z o.o.")))
                .andExpect(content().string(containsString("583-000-11-22")))
                .andExpect(content().string(containsString("Dane firmy i faktury")));
    }

    @Test
    void ka2_niepoprawnyNipOdrzucanyPrzyRejestracji() throws Exception {
        mvc.perform(rejestracjaFirmy(
                        "biuro@fala.pl", "tajnehaslo", "Kamil",
                        "Kawiarnia Fala", "12345",
                        "ul. Grunwaldzka 100, 80-244 Gdańsk", true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("NIP musi składać się z 10 cyfr")))
                .andExpect(unauthenticated());

        assertThat(konta.count()).isZero();
    }

    @Test
    void ka3_zajetyEmailNieTworzyDrugiegoKontaFirmowego() throws Exception {
        konta.save(new Konto("biuro@fala.pl", passwordEncoder.encode("tajnehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(rejestracjaFirmy(
                        "BIURO@fala.pl", "innehaslo1", "Kamil",
                        "Kawiarnia Fala", "5830001122",
                        "ul. Grunwaldzka 100, 80-244 Gdańsk", true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Konto z tym adresem już istnieje")))
                .andExpect(unauthenticated());

        assertThat(konta.count()).isEqualTo(1);
    }

    @Test
    void ka4_firmaMozeEdytowacDaneDoFaktury() throws Exception {
        konta.save(Konto.firmowe("biuro@fala.pl", passwordEncoder.encode("tajnehaslo"), "Kamil",
                "Kawiarnia Fala", "5830001122", "ul. Stara 1, 80-244 Gdańsk", TERAZ));

        mvc.perform(post("/klient/firma").with(user("biuro@fala.pl").roles("KLIENT")).with(csrf())
                        .param("nazwaFirmy", "Fala Bistro Sp. z o.o.")
                        .param("nip", "583 111 22 33")
                        .param("adresFaktury", "ul. Nowa 5, 80-233 Gdańsk"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/klient/firma"))
                .andExpect(flash().attributeExists("komunikat"));

        Konto zaktualizowane = konta.findByEmail("biuro@fala.pl").orElseThrow();
        assertThat(zaktualizowane.getNazwaFirmy()).isEqualTo("Fala Bistro Sp. z o.o.");
        assertThat(zaktualizowane.getNip()).isEqualTo("5831112233");
        assertThat(zaktualizowane.getAdresFaktury()).isEqualTo("ul. Nowa 5, 80-233 Gdańsk");
    }

    @Test
    void ka5_klientIndywidualnyMozeDodacDaneFirmy() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("tajnehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(post("/klient/firma").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("nazwaFirmy", "Studio Anna")
                        .param("nip", "583-222-33-44")
                        .param("adresFaktury", "ul. Morska 12, 80-309 Gdańsk"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/klient/firma"));

        Konto konto = konta.findByEmail("anna@example.com").orElseThrow();
        assertThat(konto.isFirmowe()).isTrue();
        assertThat(konto.getNip()).isEqualTo("5832223344");
    }

    @Test
    void ka6_dostepDoDanychFirmyTylkoDlaZalogowanegoKlienta() throws Exception {
        mvc.perform(get("/klient/firma"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logowanie"));
        mvc.perform(get("/klient/firma").with(user("kurier@example.com").roles("KURIER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/klient/firma").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void stronaStartowaZawieraLinkDoRejestracjiFirmy() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/rejestracja-firmy\"")))
                .andExpect(content().string(containsString("Dla firm (B2B)")));
    }
}
