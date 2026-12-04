package pl.kaucjarz;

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

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.rozliczenie.Cennik;
import pl.kaucjarz.rozliczenie.CennikRepository;
import pl.kaucjarz.rozliczenie.CennikService;
import pl.kaucjarz.rozliczenie.ModelProwizji;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.PrzeliczenieService;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.strefa.StrefaService;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy kryteriów US-ADM-03 (cennik i strefy).
 * KA2 (stare rozliczenia się nie zmieniają) sprawdza też HubPrzeliczenieTest (US-ADM-02 KA4).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class KonfiguracjaAdminaTest {

    static final RequestPostProcessor ADMIN = user("ola@example.com").roles("ADMIN");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacje;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired StrefaRepository strefy;
    @Autowired KontoRepository konta;
    @Autowired CennikRepository cenniki;
    @Autowired PrzeliczenieService przeliczenie;
    @Autowired StrefaService strefaService;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacje.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        cenniki.deleteAll();
        cenniki.save(new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 10, StalyZegar.TERAZ));
    }

    // ---------- Cennik ----------

    @Test
    void ka1_stalaOplataZPrzecinkiem() throws Exception {
        mvc.perform(get("/admin/cennik").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0,10 zł/szt.")));
        mvc.perform(post("/admin/cennik").with(csrf()).with(ADMIN)
                        .param("model", "STALA_ZA_SZTUKE").param("wartosc", "0,15"))
                .andExpect(redirectedUrl("/admin/cennik"))
                .andExpect(flash().attribute("komunikat",
                        "Zapisano. Nowa stawka 0,15 zł/szt. obowiązuje dla rozliczeń zatwierdzanych od teraz."));
        assertThat(przeliczenie.aktualnyCennik().getStawka()).isEqualTo(15);
        assertThat(cenniki.count()).isEqualTo(2);   // nowa wersja, stara zostaje
    }

    @Test
    void ka1_procent() throws Exception {
        mvc.perform(post("/admin/cennik").with(csrf()).with(ADMIN)
                .param("model", "PROCENT_OD_KAUCJI").param("wartosc", "15"));
        Cennik c = przeliczenie.aktualnyCennik();
        assertThat(c.getModel()).isEqualTo(ModelProwizji.PROCENT_OD_KAUCJI);
        assertThat(c.getStawka()).isEqualTo(15);
    }

    @Test
    void ka1_zleWartosciSaOdrzucane() throws Exception {
        String[][] zle = {{"PROCENT_OD_KAUCJI", "101"}, {"PROCENT_OD_KAUCJI", "-1"}, {"PROCENT_OD_KAUCJI", "abc"},
                {"STALA_ZA_SZTUKE", "10,01"}, {"STALA_ZA_SZTUKE", "-0,10"}, {"STALA_ZA_SZTUKE", ""}};
        for (String[] z : zle) {
            mvc.perform(post("/admin/cennik").with(csrf()).with(ADMIN).param("model", z[0]).param("wartosc", z[1]))
                    .andExpect(flash().attributeExists("blad"));
        }
        mvc.perform(post("/admin/cennik").with(csrf()).with(ADMIN).param("wartosc", "0,10"))
                .andExpect(flash().attribute("blad", "Wybierz model prowizji."));
        assertThat(cenniki.count()).isEqualTo(1);
    }

    @Test
    void ka6_ostrzezeniePowyzej50gr() throws Exception {
        assertThat(CennikService.ostrzezenie(ModelProwizji.STALA_ZA_SZTUKE, 50)).isFalse();
        assertThat(CennikService.ostrzezenie(ModelProwizji.PROCENT_OD_KAUCJI, 100)).isFalse();
        mvc.perform(get("/admin/cennik").with(ADMIN))
                .andExpect(content().string(not(containsString("Klient mógłby dostać 0 zł"))));
        mvc.perform(post("/admin/cennik").with(csrf()).with(ADMIN)
                .param("model", "STALA_ZA_SZTUKE").param("wartosc", "0,60"));
        mvc.perform(get("/admin/cennik").with(ADMIN))
                .andExpect(content().string(containsString("Klient mógłby dostać 0 zł")));
    }

    // ---------- Strefy ----------

    @Test
    void ka3_dodanaStrefaPrzechodziSprawdzenie() throws Exception {
        assertThat(strefaService.strefaDlaKodu("80-555")).isEmpty();
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN)
                        .param("nazwa", " Zaspa ").param("kody", "80-555, 80-556\n80-557"))
                .andExpect(redirectedUrl("/admin/strefy"))
                .andExpect(flash().attribute("komunikat", "Dodano strefę „Zaspa”, liczba kodów: 3."));
        assertThat(strefaService.strefaDlaKodu("80-556")).map(Strefa::getNazwa).hasValue("Zaspa");
        mvc.perform(get("/admin/strefy").with(ADMIN))
                .andExpect(content().string(containsString("80-555, 80-556, 80-557")));
    }

    @Test
    void ka3_zlyFormatKoduLubPustaNazwa() throws Exception {
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN).param("nazwa", "Zaspa").param("kody", "80-555, 80555"))
                .andExpect(flash().attribute("blad", "Kod „80555” ma zły format. Wymagany: NN-NNN, np. 80-233."));
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN).param("nazwa", " ").param("kody", "80-555"))
                .andExpect(flash().attribute("blad", "Podaj nazwę strefy (do 80 znaków)."));
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN).param("nazwa", "Zaspa").param("kody", " "))
                .andExpect(flash().attribute("blad", "Podaj co najmniej jeden kod pocztowy."));
        assertThat(strefy.count()).isZero();
    }

    @Test
    void ka4_wylaczenieBlokujeKodyAWlaczeniePrzywraca() throws Exception {
        Strefa s = strefy.save(new Strefa("Oliwa", Set.of("80-300")));
        mvc.perform(post("/admin/strefy/" + s.getId() + "/wylacz").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/strefy"));
        assertThat(strefaService.strefaDlaKodu("80-300")).isEmpty();
        mvc.perform(get("/admin/strefy").with(ADMIN)).andExpect(content().string(containsString("wyłączona")));
        mvc.perform(post("/admin/strefy/" + s.getId() + "/wlacz").with(csrf()).with(ADMIN));
        assertThat(strefaService.strefaDlaKodu("80-300")).isPresent();
    }

    @Test
    void ka5_kodWInnejAktywnejStrefie() throws Exception {
        strefy.save(new Strefa("Oliwa", Set.of("80-300", "80-301")));
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN).param("nazwa", "Nowa").param("kody", "80-999 80-301"))
                .andExpect(flash().attribute("blad", "Kody już obsługiwane przez inną aktywną strefę: 80-301."));
        assertThat(strefy.count()).isEqualTo(1);
    }

    @Test
    void ka5_kodZWylaczonejStrefyMoznaUzycAleNieWlaczycObu() throws Exception {
        Strefa stara = new Strefa("Stara", Set.of("80-300"));
        stara.wylacz();
        stara = strefy.save(stara);
        mvc.perform(post("/admin/strefy").with(csrf()).with(ADMIN).param("nazwa", "Nowa").param("kody", "80-300"))
                .andExpect(flash().attributeExists("komunikat"));
        mvc.perform(post("/admin/strefy/" + stara.getId() + "/wlacz").with(csrf()).with(ADMIN))
                .andExpect(flash().attribute("blad", "Kody już obsługiwane przez inną aktywną strefę: 80-300."));
        assertThat(strefy.findById(stara.getId()).orElseThrow().isAktywna()).isFalse();
    }

    @Test
    void tylkoAdmin() throws Exception {
        mvc.perform(get("/admin/cennik").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/strefy").with(csrf()).with(user("marek@example.com").roles("KURIER"))
                .param("nazwa", "X").param("kody", "80-111")).andExpect(status().isForbidden());
    }
}
