package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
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

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.rozliczenie.OperacjaKurieraRepository;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy integracyjne ekranu profilu: edycja imienia oraz zmiana hasła (/profil).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class ProfilTest {

    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired KontoRepository konta;
    @Autowired OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacjeSalda;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void wyczysc() {
        operacjeKuriera.deleteAll();
        operacjeSalda.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        konta.deleteAll();
    }

    @Test
    void niezalogowanyPrzekierowanyDoLogowania() throws Exception {
        mvc.perform(get("/profil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logowanie"));
    }

    @Test
    void zmianaImieniaZapisujeSieWBazieIPusteJestOdrzucane() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("starehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(post("/profil/dane").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("imie", "   "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Podaj imię")));
        assertThat(konta.findByEmail("anna@example.com").orElseThrow().getImie()).isEqualTo("Anna");

        mvc.perform(post("/profil/dane").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("imie", "Ania"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profil"))
                .andExpect(flash().attributeExists("komunikat"));
        assertThat(konta.findByEmail("anna@example.com").orElseThrow().getImie()).isEqualTo("Ania");
    }

    @Test
    void poprawnaZmianaHaslaZapisujeHashBcryptIPozwalaSieZalogowac() throws Exception {
        konta.save(new Konto("anna@example.com", passwordEncoder.encode("starehaslo"), "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(post("/profil/haslo").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("obecneHaslo", "starehaslo")
                        .param("noweHaslo", "nowehaslo123")
                        .param("powtorzHaslo", "nowehaslo123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profil"))
                .andExpect(flash().attributeExists("komunikat"));

        String hash = konta.findByEmail("anna@example.com").orElseThrow().getHasloHash();
        assertThat(hash).doesNotContain("nowehaslo123").startsWith("$2");
        assertThat(passwordEncoder.matches("nowehaslo123", hash)).isTrue();

        mvc.perform(formLogin("/logowanie").userParameter("email").user("anna@example.com").password("nowehaslo123"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withRoles("KLIENT"));
    }

    @Test
    void zleObecneHasloLubRoznePowtorzenieNieZmieniaHasla() throws Exception {
        String staryHash = passwordEncoder.encode("starehaslo");
        konta.save(new Konto("anna@example.com", staryHash, "Anna", Rola.KLIENT, TERAZ));

        mvc.perform(post("/profil/haslo").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("obecneHaslo", "blednehaslo")
                        .param("noweHaslo", "nowehaslo123")
                        .param("powtorzHaslo", "nowehaslo123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Obecne hasło jest nieprawidłowe")));

        mvc.perform(post("/profil/haslo").with(user("anna@example.com").roles("KLIENT")).with(csrf())
                        .param("obecneHaslo", "starehaslo")
                        .param("noweHaslo", "nowehaslo123")
                        .param("powtorzHaslo", "innehaslo999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nowe hasło i jego powtórzenie muszą być takie same")));

        assertThat(konta.findByEmail("anna@example.com").orElseThrow().getHasloHash()).isEqualTo(staryHash);
    }
}
