package pl.kaucjarz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import pl.kaucjarz.rozliczenie.Cennik;
import pl.kaucjarz.rozliczenie.CennikRepository;
import pl.kaucjarz.rozliczenie.ModelProwizji;

/** Testy kryteriów US-B2C-09 (strona startowa). KA5 (telefon, offline) sprawdzone ręcznie w przeglądarce. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class StronaStartowaTest {

    @Autowired MockMvc mvc;
    @Autowired CennikRepository cenniki;

    @BeforeEach
    void przygotuj() {
        cenniki.deleteAll();
        cenniki.save(new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 10, StalyZegar.TERAZ));
    }

    private String strona() throws Exception {
        return mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
    }

    @Test
    void ka1_hasloSprawdzenieStrefyIDwaPrzyciski() throws Exception {
        assertThat(strona())
                .contains("odbierzemy spod Twoich drzwi")
                .contains("Sprawdź, czy działamy")
                .contains("href=\"/rejestracja\"").contains("Załóż konto")
                .contains("href=\"/zostan-kurierem\"").contains("Zostań kurierem");
    }

    @Test
    void ka2_jakToDzialaWTrzechKrokach() throws Exception {
        assertThat(strona()).contains("Jak to działa").contains("Zamów odbiór")
                .contains("Wypisz kody i wystaw worki").contains("Odbierz kaucję");
    }

    @Test
    void ka3_kaucjeIAktualnaProwizjaZCennika() throws Exception {
        assertThat(strona()).contains("0,50 zł").contains("1,00 zł").contains("0,10 zł/szt.")
                .contains("28,50 zł").contains("href=\"/jak-przygotowac-worek\"");
        cenniki.save(new Cennik(ModelProwizji.PROCENT_OD_KAUCJI, 20, StalyZegar.TERAZ));
        assertThat(strona()).contains("20%").contains("28,00 zł");   // 35,00 zł − 20%
    }

    @Test
    void ka4_sekcjaDlaKurierow() throws Exception {
        assertThat(strona()).contains("Chcesz jeździć jako kurier").contains("niczego nie liczysz na miejscu");
    }

    @Test
    void ka6_zalogowanyIdzieDoPanelu() throws Exception {
        mvc.perform(get("/").with(user("a@example.com").roles("ADMIN"))).andExpect(redirectedUrl("/admin"));
    }
}
