package pl.kaucjarz.rozliczenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.CelDostawy;
import pl.kaucjarz.zlecenie.KodyWorkowService;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Worek;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy kryteriów US-KUR-04 (rozliczenie w punkcie zwrotu) i US-ADM-04 (stawka kuriera, rozliczenia z kurierami).
 * Przykład używany w testach: 40 PET + 10 puszek + 5 szkła = 55 szt., kaucja 30,00 zł,
 * prowizja 0,10 zł/szt. = 5,50 zł, klient dostaje 24,50 zł; udział kuriera 0,05 zł/szt. = 2,75 zł,
 * kurier oddaje firmie 30,00 − 2,75 = 27,25 zł.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class PunktZwrotuTest {

    static final RequestPostProcessor MAREK = user("marek@example.com").roles("KURIER");
    static final RequestPostProcessor KASIA = user("kasia@example.com").roles("KURIER");
    static final RequestPostProcessor ANNA = user("anna@example.com").roles("KLIENT");
    static final RequestPostProcessor ADMIN = user("admin@example.com").roles("ADMIN");

    @Autowired MockMvc mvc;
    @Autowired OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacjeSalda;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired CennikRepository cenniki;
    @Autowired StawkaKurieraRepository stawkiKuriera;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;
    @Autowired KodyWorkowService kody;
    @Autowired PrzeliczenieService przeliczenie;
    @Autowired TransactionTemplate tx;

    Konto anna, marek;
    Strefa strefa;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();
        operacjeSalda.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        cenniki.deleteAll();        // domyślnie 0,10 zł/szt. [Z-2]
        stawkiKuriera.deleteAll();  // domyślnie 0,05 zł/szt. (US-ADM-04 KA1)
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        marek = konta.save(new Konto("marek@example.com", "x", "Marek", Rola.KURIER, StalyZegar.TERAZ));
        konta.save(new Konto("kasia@example.com", "x", "Kasia", Rola.KURIER, StalyZegar.TERAZ));
        strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
    }

    /** Kurs Marka z 2 workami, przypisany (czeka na odbiór). */
    private Zlecenie kursMarka(LocalDate dzien) {
        Zlecenie z = new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                dzien, OknoOdbioru.OKNO_10_12, 2, null, StalyZegar.TERAZ);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, StalyZegar.TERAZ, null);
        z.przypiszKurieraDemo(marek);
        z = zlecenia.save(z);
        kody.nadajKody(z);
        return z;
    }

    /** Zlecenie odebrane przez Marka z podanym celem (oba worki zabrane). */
    private Zlecenie odebrane(CelDostawy cel, LocalDate dzien) {
        Zlecenie z = kursMarka(dzien);
        tx.executeWithoutResult(s -> {
            Zlecenie zz = zlecenia.findById(z.getId()).orElseThrow();
            zz.odebranoDemo(cel, StalyZegar.TERAZ);
            worki.findByZlecenieIdOrderByKod(zz.getId()).forEach(w -> w.oznaczOdebrany(null));
        });
        return z;
    }

    private Zlecenie doPunktu() {
        return odebrane(CelDostawy.PUNKT_ZWROTU, LocalDate.of(2026, 12, 3));
    }

    private static MockMultipartFile zdjecie(String nazwa, String typ) {
        return new MockMultipartFile("zdjecie", nazwa, typ, new byte[] {1, 2, 3});
    }

    private MockMultipartHttpServletRequestBuilder paragon(Zlecenie z, RequestPostProcessor kto, MockMultipartFile plik,
                                                          int pet, int puszki, int szklo) {
        MockMultipartHttpServletRequestBuilder req = multipart("/kurier/zlecenia/" + z.getId() + "/paragon");
        if (plik != null) {
            req.file(plik);
        }
        req.param("pet", String.valueOf(pet)).param("puszki", String.valueOf(puszki)).param("szklo", String.valueOf(szklo))
                .with(csrf()).with(kto);
        return req;
    }

    /** Rozliczenie przykładu z opisu klasy (55 szt.). */
    private void rozliczPrzyklad(Zlecenie z) throws Exception {
        mvc.perform(paragon(z, MAREK, zdjecie("paragon.jpg", "image/jpeg"), 40, 10, 5))
                .andExpect(redirectedUrl("/kurier/rozliczenie"));
    }

    private Zlecenie zBazy(Zlecenie z) {
        return zlecenia.findById(z.getId()).orElseThrow();
    }

    // ---------------- US-KUR-04 ----------------

    @Test
    void kur04_ka1_kurierWybieraCelPrzyOdbiorze() throws Exception {
        Zlecenie doHuba = kursMarka(LocalDate.of(2026, 12, 3));
        Zlecenie doPunktu = kursMarka(LocalDate.of(2026, 12, 3));
        mvc.perform(get("/kurier/zlecenia/" + doHuba.getId()).with(MAREK))
                .andExpect(content().string(containsString("Dokąd wieziesz worki?")))
                .andExpect(content().string(containsString("Do punktu zwrotu")));

        for (Zlecenie z : List.of(doHuba, doPunktu)) {
            var req = post("/kurier/zlecenia/" + z.getId() + "/odbior").with(csrf()).with(MAREK);
            List<Worek> lista = worki.findByZlecenieIdOrderByKod(z.getId());
            for (int i = 0; i < lista.size(); i++) {
                req.param("worki[" + i + "].id", lista.get(i).getId().toString()).param("worki[" + i + "].odebrany", "true");
            }
            if (z == doPunktu) {
                req.param("cel", "PUNKT_ZWROTU");
            }
            mvc.perform(req).andExpect(redirectedUrl("/kurier"));
        }
        // bez wyboru = hub (domyślnie), jak przed tą zmianą
        assertThat(zBazy(doHuba).getCelDostawy()).isEqualTo(CelDostawy.HUB);
        assertThat(zBazy(doPunktu).getCelDostawy()).isEqualTo(CelDostawy.PUNKT_ZWROTU);
        assertThat(zBazy(doPunktu).getStatus()).isEqualTo(StatusZlecenia.ODEBRANE);
    }

    @Test
    void kur04_ka2_hubNieWidziZleceniaDoPunktu() throws Exception {
        Zlecenie hub = odebrane(CelDostawy.HUB, LocalDate.of(2026, 12, 3));
        Zlecenie punkt = doPunktu();
        String kodPunktu = worki.findByZlecenieIdOrderByKod(punkt.getId()).get(0).getKod();

        mvc.perform(get("/admin/hub").with(ADMIN))
                .andExpect(content().string(containsString(zBazy(hub).getNumer())))
                .andExpect(content().string(not(containsString(zBazy(punkt).getNumer()))));
        mvc.perform(get("/admin/hub").param("kod", kodPunktu).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("rozlicza kurier w punkcie zwrotu")));
        assertThatThrownBy(() -> przeliczenie.zapiszWynik(kodPunktu, new FormularzPrzeliczenia()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("punkcie zwrotu");
    }

    @Test
    void kur04_ka3_panelPokazujeZleceniaDoRozliczeniaTakzeZPoprzednichDni() throws Exception {
        Zlecenie wczoraj = odebrane(CelDostawy.PUNKT_ZWROTU, LocalDate.of(2026, 12, 2));
        mvc.perform(get("/kurier").with(MAREK))
                .andExpect(content().string(containsString("Do rozliczenia w punkcie zwrotu")))
                .andExpect(content().string(containsString(zBazy(wczoraj).getNumer())))
                .andExpect(content().string(containsString("/kurier/zlecenia/" + wczoraj.getId() + "/paragon")));
    }

    @Test
    void kur04_ka4_paragonRozliczaKlientaIKuriera() throws Exception {
        Zlecenie z = doPunktu();
        mvc.perform(get("/kurier/zlecenia/" + z.getId() + "/paragon").with(MAREK))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("enctype=\"multipart/form-data\"")))
                .andExpect(content().string(containsString("0,05 zł/szt.")));

        mvc.perform(paragon(z, MAREK, zdjecie("paragon.jpg", "image/jpeg"), 40, 10, 5))
                .andExpect(redirectedUrl("/kurier/rozliczenie"))
                .andExpect(flash().attribute("komunikat", containsString("do oddania firmie 27,25 zł")));

        assertThat(zBazy(z).getStatus()).isEqualTo(StatusZlecenia.ROZLICZONE);
        Rozliczenie r = rozliczenia.findByZlecenieId(z.getId()).orElseThrow();
        assertThat(r.getBruttoGroszy()).isEqualTo(3000);
        assertThat(r.getProwizjaGroszy()).isEqualTo(550);
        assertThat(r.getNettoGroszy()).isEqualTo(2450);   // jak po hubie (decyzja Piotra)
        assertThat(r.getUdzialKurieraGroszy()).isEqualTo(275);
        assertThat(r.getDoOddaniaGroszy()).isEqualTo(2725);
        assertThat(r.getParagonPlik()).isEqualTo("paragon.jpg");
        assertThat(r.getOdrzuconeRazem()).isZero();
        assertThat(operacjeSalda.saldoGroszy("anna@example.com")).isEqualTo(2450);
        assertThat(operacjeKuriera.saldoGroszy("marek@example.com")).isEqualTo(2725);
    }

    @Test
    void kur04_ka5_bezZdjeciaZlyPlikLubZeroNicNieZapisuje() throws Exception {
        Zlecenie z = doPunktu();
        mvc.perform(paragon(z, MAREK, null, 10, 0, 0))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Dołącz zdjęcie paragonu")));
        mvc.perform(paragon(z, MAREK, zdjecie("paragon.txt", "text/plain"), 10, 0, 0))
                .andExpect(content().string(containsString("JPG, PNG albo PDF")));
        mvc.perform(paragon(z, MAREK, zdjecie("paragon.png", "image/png"), 0, 0, 0))
                .andExpect(content().string(containsString("co najmniej jedna sztuka")));
        mvc.perform(paragon(z, MAREK, zdjecie("paragon.png", "image/png"), -1, 0, 0))
                .andExpect(content().string(containsString("Liczba całkowita od 0 do 5000")));

        assertThat(zBazy(z).getStatus()).isEqualTo(StatusZlecenia.ODEBRANE);
        assertThat(rozliczenia.findByZlecenieId(z.getId())).isEmpty();
        assertThat(operacjeKuriera.count()).isZero();
    }

    @Test
    void kur04_ka6_kurierWidziIleMaOddacIHistorie() throws Exception {
        Zlecenie z = doPunktu();
        rozliczPrzyklad(z);
        mvc.perform(get("/kurier/rozliczenie").with(MAREK))
                .andExpect(content().string(containsString("27,25 zł")))
                .andExpect(content().string(containsString("Paragon z punktu zwrotu")))
                .andExpect(content().string(containsString(zBazy(z).getNumer())));
        mvc.perform(get("/kurier").with(MAREK))
                .andExpect(content().string(containsString("Moje rozliczenie z firmą")))
                .andExpect(content().string(containsString("27,25 zł")));
    }

    @Test
    void kur04_ka7_cudzeZlecenieIZlecenieDoHubaSaZablokowane() throws Exception {
        Zlecenie punkt = doPunktu();
        mvc.perform(paragon(punkt, KASIA, zdjecie("p.jpg", "image/jpeg"), 10, 0, 0)).andExpect(status().isForbidden());
        mvc.perform(get("/kurier/zlecenia/" + punkt.getId() + "/paragon").with(KASIA)).andExpect(status().isForbidden());

        Zlecenie hub = odebrane(CelDostawy.HUB, LocalDate.of(2026, 12, 3));
        mvc.perform(get("/kurier/zlecenia/" + hub.getId() + "/paragon").with(MAREK))
                .andExpect(redirectedUrl("/kurier"));
        mvc.perform(paragon(hub, MAREK, zdjecie("p.jpg", "image/jpeg"), 10, 0, 0))
                .andExpect(content().string(containsString("nie czeka na rozliczenie w punkcie zwrotu")));
        assertThat(zBazy(hub).getStatus()).isEqualTo(StatusZlecenia.ODEBRANE);

        rozliczPrzyklad(punkt);   // drugi raz tego samego paragonu nie da się rozliczyć
        mvc.perform(paragon(punkt, MAREK, zdjecie("p.jpg", "image/jpeg"), 10, 0, 0))
                .andExpect(content().string(containsString("nie czeka na rozliczenie w punkcie zwrotu")));
        assertThat(operacjeKuriera.saldoGroszy("marek@example.com")).isEqualTo(2725);
    }

    @Test
    void kur04_ka8_klientWidziDopiskeBezUdzialuKuriera() throws Exception {
        Zlecenie z = doPunktu();
        rozliczPrzyklad(z);
        mvc.perform(get("/klient/zlecenia/" + z.getId()).with(ANNA))
                .andExpect(content().string(containsString("Rozliczone w punkcie zwrotu (paragon z automatu).")))
                .andExpect(content().string(containsString("24,50 zł")))
                .andExpect(content().string(not(containsString("2,75 zł"))))
                .andExpect(content().string(not(containsString("udział"))));
        mvc.perform(get("/klient/historia").with(ANNA))
                .andExpect(content().string(containsString("rozliczone w punkcie zwrotu")))
                .andExpect(content().string(containsString("+24,50 zł")));
    }

    // ---------------- US-ADM-04 ----------------

    @Test
    void adm04_ka1_nowaStawkaKurieraDotyczyTylkoNowychParagonow() throws Exception {
        Zlecenie pierwsze = doPunktu();
        rozliczPrzyklad(pierwsze);   // stawka 0,05

        mvc.perform(post("/admin/cennik/kurier").param("wartoscKuriera", "0,08").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/cennik"))
                .andExpect(flash().attribute("komunikat", containsString("0,08 zł/szt.")));
        mvc.perform(post("/admin/cennik/kurier").param("wartoscKuriera", "11,00").with(csrf()).with(ADMIN))
                .andExpect(flash().attribute("blad", containsString("od 0,00 do 10,00 zł")));

        Zlecenie drugie = doPunktu();
        rozliczPrzyklad(drugie);
        assertThat(rozliczenia.findByZlecenieId(pierwsze.getId()).orElseThrow().getUdzialKurieraGroszy()).isEqualTo(275);
        Rozliczenie r2 = rozliczenia.findByZlecenieId(drugie.getId()).orElseThrow();
        assertThat(r2.getStawkaKurieraGroszy()).isEqualTo(8);
        assertThat(r2.getUdzialKurieraGroszy()).isEqualTo(440);   // 55 × 0,08
        assertThat(r2.getNettoGroszy()).isEqualTo(2450);          // klient bez zmian
    }

    @Test
    void adm04_ka2_ostrzezenieGdyStawkaKurieraWyzszaNizProwizja() throws Exception {
        mvc.perform(get("/admin/cennik").with(ADMIN))
                .andExpect(content().string(containsString("Stawka kuriera w punkcie zwrotu")))
                .andExpect(content().string(not(containsString("Firma dopłaca"))));
        mvc.perform(post("/admin/cennik/kurier").param("wartoscKuriera", "0,20").with(csrf()).with(ADMIN));
        mvc.perform(get("/admin/cennik").with(ADMIN))
                .andExpect(content().string(containsString("Firma dopłaca")));
    }

    @Test
    void adm04_ka3_ka4_listaDlugowIHistoriaKuriera() throws Exception {
        mvc.perform(get("/admin/rozliczenia-kurierow").with(ADMIN))
                .andExpect(content().string(containsString("Żaden kurier nie ma nic do oddania")));
        rozliczPrzyklad(doPunktu());
        mvc.perform(get("/admin/rozliczenia-kurierow").with(ADMIN))
                .andExpect(content().string(containsString("Marek")))
                .andExpect(content().string(containsString("27,25 zł")))
                .andExpect(content().string(not(containsString("Kasia"))));
        mvc.perform(get("/admin/rozliczenia-kurierow/" + marek.getId()).with(ADMIN))
                .andExpect(content().string(containsString("paragon.jpg")))
                .andExpect(content().string(containsString("30,00 zł")))
                .andExpect(content().string(containsString("2,75 zł")))
                .andExpect(content().string(containsString("Oznacz wpłatę")));
    }

    @Test
    void adm04_ka5_ka6_wplataZerujeDlugIDrugiRazNieDziala() throws Exception {
        rozliczPrzyklad(doPunktu());
        mvc.perform(post("/admin/rozliczenia-kurierow/" + marek.getId() + "/wplata").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/rozliczenia-kurierow/" + marek.getId()))
                .andExpect(flash().attribute("komunikat", containsString("27,25 zł")));
        assertThat(operacjeKuriera.saldoGroszy("marek@example.com")).isZero();
        mvc.perform(get("/kurier/rozliczenie").with(MAREK))
                .andExpect(content().string(containsString("Wpłata do firmy (symulacja)")));

        mvc.perform(post("/admin/rozliczenia-kurierow/" + marek.getId() + "/wplata").with(csrf()).with(ADMIN))
                .andExpect(flash().attribute("blad", containsString("nie ma nic do oddania")));
        assertThat(operacjeKuriera.count()).isEqualTo(2);
        // kurier nie może oznaczyć wpłaty sam
        mvc.perform(post("/admin/rozliczenia-kurierow/" + marek.getId() + "/wplata").with(csrf()).with(MAREK))
                .andExpect(status().isForbidden());
    }

    @Test
    void udzialKurieraNieWiekszyNizKaucja() {
        assertThat(Kalkulator.udzialKuriera(55, 5, 3000)).isEqualTo(275);
        assertThat(Kalkulator.udzialKuriera(10, 100, 500)).isEqualTo(500);
    }
}
