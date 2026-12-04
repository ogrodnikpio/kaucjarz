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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Testy kryteriów US-B2C-06 (wypłata w symulacji i darowizna). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class WyplataIDarowiznaTest {

    static final RequestPostProcessor ANNA = user("anna@example.com").roles("KLIENT");
    static final String RACHUNEK = "12 3456 7890 1234 5678 9012 3456";

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacje;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired StrefaRepository strefy;
    @Autowired KontoRepository konta;
    @Autowired FundacjaRepository fundacje;
    @Autowired SaldoService saldo;

    Konto anna;
    Fundacja fundacja;

    @BeforeEach
    void przygotuj() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacje.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        strefy.deleteAll();
        konta.deleteAll();
        fundacje.deleteAll();
        anna = konta.save(new Konto("anna@example.com", "x", "Anna", Rola.KLIENT, StalyZegar.TERAZ));
        fundacja = fundacje.save(new Fundacja("Fundacja Testowa (fikcyjna)", "opis"));
    }

    /** Saldo Anny ustawiamy jednym wpływem (tak jak po zatwierdzonym rozliczeniu). */
    private void saldoAnny(long grosze) {
        operacje.save(new OperacjaSalda(anna, OperacjaSalda.Typ.WPLYW_Z_ROZLICZENIA, grosze, null, StalyZegar.TERAZ));
    }

    @Test
    void ka1_wyplataWymagaPotwierdzeniaIZerujeSaldo() throws Exception {
        saldoAnny(2850);
        // krok 1: strona potwierdzenia, nic jeszcze nie zapisano
        mvc.perform(post("/klient/saldo/wyplata").with(csrf()).with(ANNA).param("rachunek", RACHUNEK))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Potwierdź wypłatę")))
                .andExpect(content().string(containsString("28,50 zł")))
                .andExpect(content().string(containsString("rachunek •••• 3456")));
        assertThat(saldo.saldoGroszy("anna@example.com")).isEqualTo(2850);
        // krok 2: potwierdzenie
        mvc.perform(post("/klient/saldo/wyplata/potwierdz").with(csrf()).with(ANNA)
                        .param("rachunek", "12345678901234567890123456"))
                .andExpect(redirectedUrl("/klient/historia"))
                .andExpect(flash().attribute("komunikat",
                        "Wypłata 28,50 zł zlecona. To wersja demonstracyjna: przelew nie jest wykonywany."));
        assertThat(saldo.saldoGroszy("anna@example.com")).isZero();
        List<OperacjaSalda> wyplaty = operacje.findAll().stream()
                .filter(o -> o.getTyp() == OperacjaSalda.Typ.WYPLATA).toList();
        assertThat(wyplaty).hasSize(1);
        assertThat(wyplaty.get(0).getKwotaGroszy()).isEqualTo(-2850);
        assertThat(wyplaty.get(0).getStatus()).isEqualTo("Zlecona (symulacja)");
        assertThat(wyplaty.get(0).getOdbiorca()).isEqualTo("rachunek •••• 3456");   // pełnego numeru nie zapisujemy
    }

    @Test
    void ka1_zlyNumerRachunku() throws Exception {
        saldoAnny(2850);
        for (String zly : new String[] {"", "123", "1234567890123456789012345X", "123456789012345678901234567"}) {
            mvc.perform(post("/klient/saldo/wyplata").with(csrf()).with(ANNA).param("rachunek", zly))
                    .andExpect(redirectedUrl("/klient/saldo"))
                    .andExpect(flash().attributeExists("bladRachunku"));
        }
        assertThat(WyplataService.oczyscRachunek("PL12 3456-7890 1234 5678 9012 3456")).isPresent();
        assertThat(saldo.saldoGroszy("anna@example.com")).isEqualTo(2850);
    }

    @Test
    void ka2_ponizej10zlPrzyciskNieaktywnyISerwerOdmawia() throws Exception {
        saldoAnny(999);
        mvc.perform(get("/klient/saldo").with(ANNA))
                .andExpect(content().string(containsString("Wypłata możliwa od <span>10,00 zł</span> salda.")))
                .andExpect(content().string(containsString("disabled=\"disabled\">Wypłać całe saldo")));
        // nawet gdyby ktoś wysłał formularz ręcznie
        mvc.perform(post("/klient/saldo/wyplata/potwierdz").with(csrf()).with(ANNA)
                        .param("rachunek", "12345678901234567890123456"))
                .andExpect(redirectedUrl("/klient/saldo"))
                .andExpect(flash().attribute("blad", "Wypłata możliwa od 10,00 zł salda"));
        assertThat(saldo.saldoGroszy("anna@example.com")).isEqualTo(999);
    }

    @Test
    void ka2_od10zlPrzyciskAktywny() throws Exception {
        saldoAnny(1000);
        mvc.perform(get("/klient/saldo").with(ANNA))
                .andExpect(content().string(not(containsString("Wypłata możliwa od"))))
                .andExpect(content().string(not(containsString("disabled=\"disabled\">Wypłać całe saldo"))));
    }

    @Test
    void ka3_darowiznaBezMinimum() throws Exception {
        saldoAnny(150);
        mvc.perform(post("/klient/saldo/darowizna").with(csrf()).with(ANNA).param("fundacjaId", fundacja.getId().toString()))
                .andExpect(content().string(containsString("Potwierdź darowiznę")))
                .andExpect(content().string(containsString("Fundacja Testowa (fikcyjna)")));
        mvc.perform(post("/klient/saldo/darowizna/potwierdz").with(csrf()).with(ANNA)
                        .param("fundacjaId", fundacja.getId().toString()))
                .andExpect(redirectedUrl("/klient/historia"))
                .andExpect(flash().attribute("komunikat", "Dziękujemy! Przekazano 1,50 zł fundacji."));
        assertThat(saldo.saldoGroszy("anna@example.com")).isZero();
    }

    @Test
    void ka3_bezFundacjiIPrzyPustymSaldzie() throws Exception {
        mvc.perform(post("/klient/saldo/darowizna").with(csrf()).with(ANNA))
                .andExpect(flash().attribute("bladFundacji", "Wybierz fundację z listy."));
        mvc.perform(post("/klient/saldo/darowizna/potwierdz").with(csrf()).with(ANNA)
                        .param("fundacjaId", fundacja.getId().toString()))
                .andExpect(flash().attribute("blad", "Saldo jest puste, nie ma czego przekazać"));
        assertThat(operacje.count()).isZero();
    }

    @Test
    void ka4_historiaPokazujeOdbiorceIStatus() throws Exception {
        saldoAnny(3000);
        mvc.perform(post("/klient/saldo/darowizna/potwierdz").with(csrf()).with(ANNA)
                .param("fundacjaId", fundacja.getId().toString()));
        saldoAnny(1200);
        mvc.perform(post("/klient/saldo/wyplata/potwierdz").with(csrf()).with(ANNA)
                .param("rachunek", "12345678901234567890123456"));
        mvc.perform(get("/klient/historia").with(ANNA))
                .andExpect(content().string(containsString("Darowizna na fundację")))
                .andExpect(content().string(containsString("Fundacja Testowa (fikcyjna)")))
                .andExpect(content().string(containsString("−30,00 zł")))
                .andExpect(content().string(containsString("rachunek •••• 3456")))
                .andExpect(content().string(containsString("Zlecona (symulacja)")))
                .andExpect(content().string(containsString("−12,00 zł")))
                .andExpect(content().string(containsString("3 grudnia 2026, 20:00")));
    }

    @Test
    void pulpitMaLinkDoSalda() throws Exception {
        mvc.perform(get("/klient").with(ANNA))
                .andExpect(content().string(containsString("/klient/saldo")));
    }
}
