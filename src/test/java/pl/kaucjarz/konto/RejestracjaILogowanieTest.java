package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
 * Testy kryteriów akceptacji US-B2C-01. Każdy test ma w nazwie numer kryterium (KA1..KA6).
 * Uruchom: ./mvnw test
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class RejestracjaILogowanieTest {

    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired KontoRepository konta;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void wyczyscBaze() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();     // worki wskazują na zlecenia, więc najpierw one
        zlecenia.deleteAll();   // zlecenia wskazują na konta, więc najpierw one
        konta.deleteAll();
    }

    private MockHttpServletRequestBuilder rejestracja(String email, String haslo, String imie, boolean zgoda) {
        MockHttpServletRequestBuilder req = post("/rejestracja").with(csrf())
                .param("email", email)
                .param("haslo", haslo)
                .param("imie", imie);
        if (zgoda) {
            req.param("zgodaPolityka", "true");
        }
        return req;
    }

    @Test
    void ka1_poprawnaRejestracjaTworzyKlientaLogujeIPokazujePulpit() throws Exception {
        mvc.perform(rejestracja("Jan.Testowy@Example.com ", "tajnehaslo", "Jan", true))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/klient"))
                .andExpect(authenticated().withUsername("jan.testowy@example.com").withRoles("KLIENT"));

        Konto konto = konta.findByEmail("jan.testowy@example.com").orElseThrow();
        assertThat(konto.getRola()).isEqualTo(Rola.KLIENT);
        assertThat(konto.getImie()).isEqualTo("Jan");
        assertThat(konto.getZgodaPolitykaAt()).isEqualTo(TERAZ);   // czas z wstrzykiwanego Clock
    }

    @Test
    void ka1_pulpitKlientaWitaPoImieniu() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("tajnehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(get("/klient").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cześć, <span>Anna</span>!")));
    }

    @Test
    void ka2_zajetyEmailPokazujeKomunikatIKontoNiePowstaje() throws Exception {
        mvc.perform(rejestracja("jan@example.com", "tajnehaslo", "Jan", true));
        assertThat(konta.count()).isEqualTo(1);

        // ten sam adres innymi literami
        mvc.perform(rejestracja("JAN@example.com", "innehaslo1", "Janek", true))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formularz", "email"))
                .andExpect(content().string(containsString("Konto z tym adresem już istnieje")))
                .andExpect(unauthenticated());

        assertThat(konta.count()).isEqualTo(1);
    }

    @Test
    void ka3_brakZgodyNieTworzyKontaIZaznaczaPole() throws Exception {
        mvc.perform(rejestracja("jan@example.com", "tajnehaslo", "Jan", false))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formularz", "zgodaPolityka"))
                .andExpect(content().string(containsString("Musisz zaakceptować politykę prywatności")))
                .andExpect(content().string(containsString("form-check-input is-invalid")))
                .andExpect(unauthenticated());

        assertThat(konta.count()).isZero();
    }

    @Test
    void walidacja_zaKrotkieHasloNieTworzyKonta() throws Exception {
        mvc.perform(rejestracja("jan@example.com", "krotkie", "Jan", true))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("formularz", "haslo"));
        assertThat(konta.count()).isZero();
    }

    @Test
    void walidacja_hasloDluzszeNiz72BajtyNiePowodujeBledu500() throws Exception {
        String dlugie = "ż".repeat(40);   // 40 znaków, ale 80 bajtów
        mvc.perform(rejestracja("jan@example.com", dlugie, "Jan", true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hasło jest za długie")));
        assertThat(konta.count()).isZero();
    }

    @Test
    void ka4_poprawneDaneLogujaDoPanelu() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("tajnehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(formLogin("/logowanie").userParameter("email").user("anna@example.com").password("tajnehaslo"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withRoles("KLIENT"));
    }

    @Test
    void ka4_zleHasloIBrakKontaDajaTenSamOgolnyKomunikat() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("tajnehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(formLogin("/logowanie").userParameter("email").user("anna@example.com").password("zlehaslo1"))
                .andExpect(redirectedUrl("/logowanie?blad"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/logowanie").userParameter("email").user("nieznany@example.com").password("tajnehaslo"))
                .andExpect(redirectedUrl("/logowanie?blad"))
                .andExpect(unauthenticated());

        mvc.perform(get("/logowanie").param("blad", ""))
                .andExpect(content().string(containsString("Nieprawidłowy e-mail lub hasło")));
    }

    @Test
    void ka5_klientNieWejdzieDoPaneluKurieraAniAdmina() throws Exception {
        mvc.perform(get("/kurier").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void ka5_niezalogowanyJestKierowanyDoLogowania() throws Exception {
        mvc.perform(get("/klient"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logowanie"));
    }

    @Test
    void ka6_hasloZapisaneJakoHashBcrypt() throws Exception {
        mvc.perform(rejestracja("jan@example.com", "tajnehaslo", "Jan", true));

        String hash = konta.findByEmail("jan@example.com").orElseThrow().getHasloHash();
        assertThat(hash).doesNotContain("tajnehaslo").startsWith("$2");   // $2a$ / $2b$ = BCrypt
        assertThat(passwordEncoder.matches("tajnehaslo", hash)).isTrue();
    }
}
