package pl.kaucjarz.rozliczenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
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

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Worek;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Testy kryteriów US-ADM-02 (przeliczenie w hubie) i US-B2C-04 KA4 (rozliczenie u klienta). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class HubPrzeliczenieTest {

    static final RequestPostProcessor ADMIN = user("admin@example.com").roles("ADMIN");
    static final RequestPostProcessor ANNA = user("anna@example.com").roles("KLIENT");

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired WorekRepository worki;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired OperacjaSaldaRepository operacje;
    @Autowired CennikRepository cenniki;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;

    Zlecenie z;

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
        Konto anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        Strefa strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
        // zlecenie ODEBRANE z dwoma workami
        Zlecenie nowe = new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                LocalDate.of(2026, 12, 3), OknoOdbioru.OKNO_10_12, 2, null, StalyZegar.TERAZ);
        nowe.ustawStatusDemo(StatusZlecenia.PRZYPISANE, StalyZegar.TERAZ, null);
        nowe.ustawStatusDemo(StatusZlecenia.ODEBRANE, StalyZegar.TERAZ, null);
        z = zlecenia.save(nowe);
        worki.save(new Worek("KW-000001", z, "przepełniony"));
        worki.save(new Worek("KW-000002", z, null));
    }

    private MockHttpServletRequestBuilder przelicz(String kod, int pet, int puszki, int szklo,
                                                   int bezZnaku, int zgniecione, int nieczytelny) {
        return post("/admin/hub/worki/" + kod).with(csrf()).with(ADMIN)
                .param("pet", "" + pet).param("puszki", "" + puszki).param("szklo", "" + szklo)
                .param("bezZnaku", "" + bezZnaku).param("zgniecione", "" + zgniecione)
                .param("nieczytelnyKod", "" + nieczytelny);
    }

    private StatusZlecenia statusZBazy() {
        return zlecenia.findById(z.getId()).orElseThrow().getStatus();
    }

    @Test
    void ka1_szukanieWorkaPoKodziePokazujeZlecenieKlientaINotatki() throws Exception {
        mvc.perform(get("/admin/hub").param("kod", "kw-000001").with(ADMIN))
                .andExpect(redirectedUrl("/admin/hub/worki/KW-000001"));
        mvc.perform(get("/admin/hub/worki/KW-000001").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(z.getNumer())))
                .andExpect(content().string(containsString("Anna")))
                .andExpect(content().string(containsString("przepełniony")));
        mvc.perform(get("/admin/hub").param("kod", "KW-999999").with(ADMIN))
                .andExpect(content().string(containsString("Nie ma worka o kodzie KW-999999")));
    }

    @Test
    void ka2_wynikZapisujeSiePrzyWorku() throws Exception {
        mvc.perform(przelicz("KW-000001", 30, 10, 2, 1, 0, 0))
                .andExpect(redirectedUrl("/admin/hub/zlecenia/" + z.getId()));
        Worek w = worki.findByKod("KW-000001").orElseThrow();
        assertThat(w.isPrzeliczony()).isTrue();
        assertThat(w.getPrzyjetePet()).isEqualTo(30);
        assertThat(w.getOdrzuconeBezZnaku()).isEqualTo(1);
        // jeden z dwóch worków -> zlecenie dalej ODEBRANE
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.ODEBRANE);
    }

    @Test
    void ka2_liczbyCalkowiteNieujemne() throws Exception {
        mvc.perform(przelicz("KW-000001", -1, 0, 0, 0, 0, 0))
                .andExpect(model().attributeHasFieldErrors("formularz", "pet"));
        mvc.perform(post("/admin/hub/worki/KW-000001").with(csrf()).with(ADMIN)
                        .param("pet", "2.5").param("puszki", "0").param("szklo", "0")
                        .param("bezZnaku", "0").param("zgniecione", "0").param("nieczytelnyKod", "0"))
                .andExpect(model().attributeHasFieldErrors("formularz", "pet"));
        assertThat(worki.findByKod("KW-000001").orElseThrow().isPrzeliczony()).isFalse();
    }

    @Test
    void ka3_ka4_ka6_pelnyPrzeplywZPrzyklademZWymagan() throws Exception {
        // razem: 40 PET, 20 puszek, 5 szkła (jak w US-B2C-05 KA3) + 4 odrzucone
        mvc.perform(przelicz("KW-000001", 25, 20, 0, 2, 1, 0));
        mvc.perform(przelicz("KW-000002", 15, 0, 5, 0, 0, 1));
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.PRZELICZONE);   // KA3

        mvc.perform(get("/admin/hub/zlecenia/" + z.getId()).with(ADMIN))
                .andExpect(content().string(containsString("35,00 zł")))
                .andExpect(content().string(containsString("−6,50 zł")))   // KA6: odrzucone bez prowizji
                .andExpect(content().string(containsString("28,50 zł")))
                .andExpect(content().string(containsString("Zatwierdź rozliczenie")));

        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN))
                .andExpect(flash().attributeExists("komunikat"));

        // KA4
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.ROZLICZONE);
        Rozliczenie r = rozliczenia.findByZlecenieId(z.getId()).orElseThrow();
        assertThat(r.getNettoGroszy()).isEqualTo(2850);
        assertThat(r.getStawkaProwizji()).isEqualTo(10);
        assertThat(r.getOdrzuconeRazem()).isEqualTo(4);
        assertThat(operacje.saldoGroszy("anna@example.com")).isEqualTo(2850);
    }

    @Test
    void ka4_zmianaCennikaPoZatwierdzeniuNieZmieniaRozliczenia() throws Exception {
        mvc.perform(przelicz("KW-000001", 10, 0, 0, 0, 0, 0));
        mvc.perform(przelicz("KW-000002", 10, 0, 0, 0, 0, 0));
        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN));

        cenniki.save(new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 20, StalyZegar.TERAZ.plusSeconds(60)));

        Rozliczenie r = rozliczenia.findByZlecenieId(z.getId()).orElseThrow();
        assertThat(r.getProwizjaGroszy()).isEqualTo(200);   // 20 szt. × 0,10 zł
        mvc.perform(get("/admin/hub/zlecenia/" + z.getId()).with(ADMIN))
                .andExpect(content().string(containsString("0,10 zł/szt.")));
    }

    @Test
    void ka5_poprawkaPrzedZatwierdzeniemPrzeliczaPodsumowanie() throws Exception {
        mvc.perform(przelicz("KW-000001", 10, 0, 0, 0, 0, 0));
        mvc.perform(przelicz("KW-000002", 10, 0, 0, 0, 0, 0));
        mvc.perform(get("/admin/hub/zlecenia/" + z.getId()).with(ADMIN))
                .andExpect(content().string(containsString("10,00 zł")));
        mvc.perform(przelicz("KW-000002", 30, 0, 0, 0, 0, 0));   // poprawka
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.PRZELICZONE);
        mvc.perform(get("/admin/hub/zlecenia/" + z.getId()).with(ADMIN))
                .andExpect(content().string(containsString("20,00 zł")));
    }

    @Test
    void ka5_poZatwierdzeniuEdycjaZablokowana() throws Exception {
        mvc.perform(przelicz("KW-000001", 10, 0, 0, 0, 0, 0));
        mvc.perform(przelicz("KW-000002", 10, 0, 0, 0, 0, 0));
        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN));

        mvc.perform(przelicz("KW-000001", 99, 0, 0, 0, 0, 0))
                .andExpect(flash().attributeExists("blad"));
        assertThat(worki.findByKod("KW-000001").orElseThrow().getPrzyjetePet()).isEqualTo(10);
        // drugie zatwierdzenie nie dubluje wpływu na saldo
        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN))
                .andExpect(flash().attributeExists("blad"));
        assertThat(operacje.saldoGroszy("anna@example.com")).isEqualTo(1000 - 200);
    }

    @Test
    void zatwierdzenieZanimWszystkieWorkiPrzeliczoneNiedozwolone() throws Exception {
        mvc.perform(przelicz("KW-000001", 10, 0, 0, 0, 0, 0));
        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN))
                .andExpect(flash().attributeExists("blad"));
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.ODEBRANE);
        assertThat(operacje.count()).isZero();
    }

    @Test
    void b2c04_ka4_klientWidziPrzeliczeniePoTypachOdrzuconeIKwoty() throws Exception {
        mvc.perform(przelicz("KW-000001", 25, 20, 0, 2, 1, 0));
        mvc.perform(przelicz("KW-000002", 15, 0, 5, 0, 0, 1));
        mvc.perform(post("/admin/hub/zlecenia/" + z.getId() + "/zatwierdz").with(csrf()).with(ADMIN));

        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("Butelka plastikowa do 3 l")))
                .andExpect(content().string(containsString("<span>40</span> szt.")))
                .andExpect(content().string(containsString("bez znaku kaucji <span>2</span>")))
                .andExpect(content().string(containsString("zgniecione <span>1</span>")))
                .andExpect(content().string(containsString("nieczytelny kod <span>1</span>")))
                .andExpect(content().string(containsString("28,50 zł")))
                .andExpect(content().string(containsString("Rozliczone")));
    }

    @Test
    void tylkoAdminWHubie() throws Exception {
        mvc.perform(get("/admin/hub").with(ANNA)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/hub").with(user("k@example.com").roles("KURIER"))).andExpect(status().isForbidden());
    }

    @Test
    void ka1_listaZlecenZKodamiOdebranychWorkow() throws Exception {
        worki.save(nieodebrany("KW-000003"));
        mvc.perform(get("/admin/hub").with(ADMIN))
                .andExpect(content().string(containsString(z.getNumer())))
                .andExpect(content().string(containsString("href=\"/admin/hub/worki/KW-000001\"")))
                .andExpect(content().string(containsString("href=\"/admin/hub/worki/KW-000002\"")))
                .andExpect(content().string(not(containsString("KW-000003"))));
    }

    @Test
    void ka1_workiDoKliknieciaBezWpisywaniaKodu() throws Exception {
        mvc.perform(przelicz("KW-000001", 10, 0, 0, 0, 0, 0));
        mvc.perform(get("/admin/hub").with(ADMIN))
                .andExpect(content().string(containsString("Anna")))   // klient widoczny na liście
                .andExpect(content().string(containsString(">przeliczony, popraw<")))   // KW-000001
                .andExpect(content().string(containsString(">przelicz<")))              // KW-000002
                .andExpect(content().string(containsString("Nie widzisz worka na liście? Wyszukaj po kodzie")))
                .andExpect(content().string(not(containsString("autofocus"))));   // pole kodu nie jest na pierwszym planie
    }

    @Test
    void z6_nieodebranyWorekNieTrafiaDoHubaINieBlokujeRozliczenia() throws Exception {
        worki.save(nieodebrany("KW-000003"));
        mvc.perform(get("/admin/hub/worki/KW-000003").with(ADMIN)).andExpect(status().isNotFound());
        mvc.perform(get("/admin/hub").param("kod", "KW-000003").with(ADMIN))
                .andExpect(content().string(containsString("nie został odebrany przez kuriera (nieodebrany)")));
        mvc.perform(przelicz("KW-000001", 25, 20, 0, 0, 0, 0));
        mvc.perform(przelicz("KW-000002", 15, 0, 5, 0, 0, 0));
        assertThat(statusZBazy()).isEqualTo(StatusZlecenia.PRZELICZONE);   // trzeci worek nie blokuje
    }

    /** Worek, którego kurier nie zabrał (US-KUR-02 KA3). */
    private Worek nieodebrany(String kod) {
        Worek w = new Worek(kod, z);
        w.oznaczNieodebrany();
        return w;
    }

    @Test
    void nieistniejacyWorekTo404() throws Exception {
        mvc.perform(get("/admin/hub/worki/KW-999999").with(ADMIN)).andExpect(status().isNotFound());
    }
}
