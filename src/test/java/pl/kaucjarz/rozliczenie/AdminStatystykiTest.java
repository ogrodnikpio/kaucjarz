package pl.kaucjarz.rozliczenie;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import pl.kaucjarz.StalyZegar;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy integracyjne dashboardu statystyk admina (/admin/statystyki).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class AdminStatystykiTest {

    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacjeSalda;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;

    @BeforeEach
    void wyczysc() {
        operacjeKuriera.deleteAll();
        operacjeSalda.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        konta.deleteAll();
        strefy.deleteAll();
    }

    @Test
    void dostepTylkoDlaAdmina() throws Exception {
        mvc.perform(get("/admin/statystyki"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logowanie"));
        mvc.perform(get("/admin/statystyki").with(user("klient@example.com").roles("KLIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/statystyki").with(user("kurier@example.com").roles("KURIER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void panelAdminaPokazujePodstawoweKpiIKafelStatystyk() throws Exception {
        konta.save(new Konto("admin@example.com", "hash", "Ola", Rola.ADMIN, TERAZ));

        mvc.perform(get("/admin").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Zysk firmy")))
                .andExpect(content().string(containsString("Kaucja brutto")))
                .andExpect(content().string(containsString("Pełne statystyki")))
                .andExpect(content().string(containsString("href=\"/admin/statystyki\"")))
                .andExpect(content().string(containsString("Statystyki")));
    }

    @Test
    void dashboardPokazujeZliczoneKwotyOpakowaniaIStrefy() throws Exception {
        konta.save(new Konto("admin@example.com", "hash", "Ola", Rola.ADMIN, TERAZ));
        Konto firma = konta.save(Konto.firmowe("biuro@fala.pl", "hash", "Kamil",
                "Kawiarnia Fala", "5830001122", "ul. Grunwaldzka 100", TERAZ));
        Strefa wrzeszcz = strefy.save(new Strefa("Gdańsk Wrzeszcz", Set.of("80-233")));

        Zlecenie z = new Zlecenie(firma, wrzeszcz, "Grunwaldzka 100", "80-233", "Gdańsk", null,
                LocalDate.of(2026, 12, 5), OknoOdbioru.OKNO_08_10, 2, null, TERAZ);
        z.ustawStatusDemo(StatusZlecenia.ROZLICZONE, TERAZ, null);
        z = zlecenia.save(z);

        Cennik cennik = new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 10, TERAZ);
        Map<TypOpakowania, Integer> sztuki = new EnumMap<>(TypOpakowania.class);
        sztuki.put(TypOpakowania.PET, 40);
        sztuki.put(TypOpakowania.PUSZKA, 20);
        sztuki.put(TypOpakowania.SZKLO, 5);
        Wynik wynik = Kalkulator.policz(sztuki, 3, cennik.getModel(), cennik.getStawka());
        rozliczenia.save(new Rozliczenie(z, wynik, new int[] { 2, 1, 0 }, cennik, TERAZ));

        mvc.perform(get("/admin/statystyki").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("35,00 zł")))   // brutto
                .andExpect(content().string(containsString("6,50 zł")))    // zysk firmy / prowizja
                .andExpect(content().string(containsString("28,50 zł")))   // netto klientów
                .andExpect(content().string(containsString("65 szt.")))    // przyjęte razem
                .andExpect(content().string(containsString("Gdańsk Wrzeszcz")));
    }
}
