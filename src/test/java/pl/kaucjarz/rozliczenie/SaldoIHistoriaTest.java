package pl.kaucjarz.rozliczenie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/** Testy kryteriów US-B2C-05 (saldo i historia rozliczeń). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class SaldoIHistoriaTest {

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
    @Autowired PrzeliczenieService przeliczenie;

    Konto anna;
    Strefa strefa;
    int nastepnyKod = 1;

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
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        konta.save(new Konto("ewa@example.com", "x", "Ewa", Rola.KLIENT, StalyZegar.TERAZ));
        strefa = strefy.save(new Strefa("Testowo", Set.of("80-100")));
    }

    /** Zlecenie Anny z jednym workiem przeliczonym jak podano; zatwierdzone, jeśli zatwierdz = true. */
    private Zlecenie przeliczone(int pet, int puszki, int szklo, int odrzucone, boolean zatwierdz) {
        Zlecenie z = new Zlecenie(anna, strefa, "Testowa 1", "80-100", "Gdańsk", null,
                LocalDate.of(2026, 12, 3), OknoOdbioru.OKNO_10_12, 1, null, StalyZegar.TERAZ);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, StalyZegar.TERAZ, null);
        z.ustawStatusDemo(StatusZlecenia.ODEBRANE, StalyZegar.TERAZ, null);
        z = zlecenia.save(z);
        String kod = String.format("KW-%06d", nastepnyKod++);
        worki.save(new Worek(kod, z, null));
        FormularzPrzeliczenia f = new FormularzPrzeliczenia();
        f.setPet(pet);
        f.setPuszki(puszki);
        f.setSzklo(szklo);
        f.setZgniecione(odrzucone);
        przeliczenie.zapiszWynik(kod, f);
        if (zatwierdz) {
            przeliczenie.zatwierdz(z.getId());
        }
        return z;
    }

    @Test
    void ka1_pulpitPokazujeSaldoWZlotych() throws Exception {
        mvc.perform(get("/klient").with(ANNA))
                .andExpect(content().string(containsString("0,00 zł")));
        przeliczone(40, 20, 5, 0, true);
        mvc.perform(get("/klient").with(ANNA))
                .andExpect(content().string(containsString("28,50 zł")));
    }

    @Test
    void ka2_historiaZeSzczegolamiRozliczenia() throws Exception {
        Zlecenie z = przeliczone(40, 20, 5, 3, true);
        mvc.perform(get("/klient/historia").with(ANNA))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rozliczenie zlecenia")))
                .andExpect(content().string(containsString(z.getNumer())))
                .andExpect(content().string(containsString("3 grudnia 2026, 20:00")))
                .andExpect(content().string(containsString("Butelka plastikowa do 3 l</span>:\n                    <span>40</span>")))
                .andExpect(content().string(containsString("odrzucone: <span>3</span>")))
                .andExpect(content().string(containsString("brutto <span>35,00 zł</span>")))
                .andExpect(content().string(containsString("prowizja <span>6,50 zł</span>")))
                .andExpect(content().string(containsString("+28,50 zł")));
    }

    @Test
    void ka2_wyplataPokazujeSieJakoOperacjaObciazajaca() throws Exception {
        przeliczone(40, 20, 5, 0, true);
        operacje.save(new OperacjaSalda(anna, OperacjaSalda.Typ.WYPLATA, -2000, null, StalyZegar.TERAZ.plusSeconds(60)));
        mvc.perform(get("/klient/historia").with(ANNA))
                .andExpect(content().string(containsString("Wypłata")))
                .andExpect(content().string(containsString("−20,00 zł")))
                .andExpect(content().string(containsString("8,50 zł")));   // saldo 28,50 − 20,00
    }

    @Test
    void ka3_kwotyZPrzykladu() {
        przeliczone(40, 20, 5, 0, true);
        Rozliczenie r = rozliczenia.findAll().getFirst();
        assertThat(r.getBruttoGroszy()).isEqualTo(3500);
        assertThat(r.getProwizjaGroszy()).isEqualTo(650);
        assertThat(r.getNettoGroszy()).isEqualTo(2850);
        assertThat(operacje.saldoGroszy("anna@example.com")).isEqualTo(2850);
    }

    @Test
    void ka4_odrzuconeNieZwiekszajaKaucjiAniProwizji() {
        przeliczone(40, 20, 5, 10, true);
        Rozliczenie r = rozliczenia.findAll().getFirst();
        assertThat(r.getBruttoGroszy()).isEqualTo(3500);
        assertThat(r.getProwizjaGroszy()).isEqualTo(650);
    }

    @Test
    void ka5_nierozliczoneNieWchodziDoSalda() throws Exception {
        przeliczone(40, 20, 5, 0, true);
        przeliczone(100, 0, 0, 0, false);   // PRZELICZONE, ale niezatwierdzone
        assertThat(operacje.saldoGroszy("anna@example.com")).isEqualTo(2850);
        mvc.perform(get("/klient").with(ANNA))
                .andExpect(content().string(containsString("28,50 zł")));
    }

    @Test
    void ka6_staraStawkaWHistoriiPoZmianieCennika() throws Exception {
        przeliczone(40, 20, 5, 0, true);   // przy 0,10 zł/szt.
        cenniki.save(new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 15, StalyZegar.TERAZ.plusSeconds(60)));
        przeliczone(10, 0, 0, 0, true);    // przy 0,15 zł/szt.

        mvc.perform(get("/klient/historia").with(ANNA))
                .andExpect(content().string(containsString("(<span>0,10 zł/szt.</span>)")))
                .andExpect(content().string(containsString("(<span>0,15 zł/szt.</span>)")))
                .andExpect(content().string(containsString("prowizja <span>6,50 zł</span>")));
    }

    @Test
    void historiaInnegoKlientaJestNiewidoczna() throws Exception {
        Zlecenie z = przeliczone(40, 20, 5, 0, true);
        mvc.perform(get("/klient/historia").with(user("ewa@example.com").roles("KLIENT")))
                .andExpect(content().string(not(containsString(z.getNumer()))))
                .andExpect(content().string(containsString("Nie masz jeszcze rozliczeń")));
    }
}
