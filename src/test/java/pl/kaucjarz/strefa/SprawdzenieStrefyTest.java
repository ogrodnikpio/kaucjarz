package pl.kaucjarz.strefa;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Testy kryteriów US-B2C-03 (sprawdzenie strefy na stronie głównej). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class SprawdzenieStrefyTest {

    @Autowired MockMvc mvc;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaKurieraRepository operacjeKuriera;
    @Autowired StrefaRepository strefy;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired pl.kaucjarz.zlecenie.WorekRepository worki;
    @Autowired pl.kaucjarz.rozliczenie.OperacjaSaldaRepository operacjeSalda;
    @Autowired pl.kaucjarz.rozliczenie.RozliczenieRepository rozliczeniaRepo;

    @BeforeEach
    void przygotujStrefy() {
        operacjeKuriera.deleteAll();   // saldo kuriera (US-KUR-04) wskazuje na zlecenia i konta
        operacjeSalda.deleteAll();
        rozliczeniaRepo.deleteAll();
        worki.deleteAll();     // worki wskazują na zlecenia, więc najpierw one
        zlecenia.deleteAll();
        strefy.deleteAll();
        strefy.save(new Strefa("Testowo Górne", Set.of("80-100", "80-101")));
        Strefa wylaczona = new Strefa("Testowo Wyłączone", Set.of("80-900"));
        wylaczona.wylacz();
        strefy.save(wylaczona);
    }

    @Test
    void ka1_kodZeStrefyPokazujeNazweIPrzyciskZamowienia() throws Exception {
        mvc.perform(get("/").param("kod", "80-100"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Obsługujemy Twój adres")))
                .andExpect(content().string(containsString("Testowo Górne")))
                .andExpect(content().string(containsString("/klient/zamowienie?kod=80-100")));
    }

    @Test
    void ka2_kodSpozaStrefyPokazujeListeDzielnic() throws Exception {
        mvc.perform(get("/").param("kod", "00-001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jeszcze tu nie działamy")))
                .andExpect(content().string(containsString("<li>Testowo Górne</li>")))
                // wyłączonej strefy nie pokazujemy jako obsługiwanej
                .andExpect(content().string(not(containsString("Testowo Wyłączone"))));
    }

    @Test
    void ka3_zlyFormatPokazujeBladFormatu() throws Exception {
        for (String zly : new String[] {"80233", "abc", "80-23", "80-2333"}) {
            mvc.perform(get("/").param("kod", zly))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("w formacie NN-NNN")))
                    .andExpect(content().string(not(containsString("Obsługujemy Twój adres"))));
        }
    }

    @Test
    void ka4_wylaczonaStrefaToJeszczeTuNieDzialamy() throws Exception {
        mvc.perform(get("/").param("kod", "80-900"))
                .andExpect(content().string(containsString("Jeszcze tu nie działamy")));
    }

    @Test
    void stronaGlownaDostepnaBezLogowania_aZalogowanyIdzieDoPanelu() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sprawdź")));
        mvc.perform(get("/").with(user("a@example.com").roles("KLIENT")))
                .andExpect(redirectedUrl("/klient"));
    }
}
