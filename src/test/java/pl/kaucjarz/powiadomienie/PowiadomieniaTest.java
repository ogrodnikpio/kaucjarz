package pl.kaucjarz.powiadomienie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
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
import pl.kaucjarz.rozliczenie.OperacjaKurieraRepository;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.AnulowanieService;
import pl.kaucjarz.zlecenie.OdbiorService;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.PowodNieodebrania;
import pl.kaucjarz.zlecenie.PrzypisywanieService;
import pl.kaucjarz.zlecenie.WolneZleceniaService;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Testy integracyjne powiadomień w aplikacji (/powiadomienia + dzwonek w menu).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(StalyZegar.class)
class PowiadomieniaTest {

    static final Instant TERAZ = StalyZegar.TERAZ;

    @Autowired MockMvc mvc;
    @Autowired PowiadomienieRepository powiadomieniaRepo;
    @Autowired PowiadomienieService powiadomienia;
    @Autowired PrzypisywanieService przypisywanie;
    @Autowired AnulowanieService anulowanie;
    @Autowired WolneZleceniaService wolneZlecenia;
    @Autowired OdbiorService odbior;
    @Autowired OperacjaKurieraRepository operacjeKuriera;
    @Autowired OperacjaSaldaRepository operacjeSalda;
    @Autowired RozliczenieRepository rozliczenia;
    @Autowired WorekRepository worki;
    @Autowired ZlecenieRepository zlecenia;
    @Autowired KontoRepository konta;
    @Autowired StrefaRepository strefy;

    @BeforeEach
    void wyczysc() {
        powiadomieniaRepo.deleteAll();
        operacjeKuriera.deleteAll();
        operacjeSalda.deleteAll();
        rozliczenia.deleteAll();
        worki.deleteAll();
        zlecenia.deleteAll();
        konta.deleteAll();
        strefy.deleteAll();
    }

    @Test
    void niezalogowanyPrzekierowanyDoLogowania() throws Exception {
        mvc.perform(get("/powiadomienia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logowanie"));
    }

    @Test
    void przypisanieKurieraTworzyPowiadomieniaDlaKlientaIKuriera() throws Exception {
        Konto klient = konta.save(new Konto("anna@example.com", "hash", "Anna", Rola.KLIENT, TERAZ));
        Konto kurier = konta.save(new Konto("marek@example.com", "hash", "Marek", Rola.KURIER, TERAZ));
        Strefa wrzeszcz = strefy.save(new Strefa("Gdańsk Wrzeszcz", Set.of("80-233")));
        Zlecenie z = zlecenia.save(new Zlecenie(klient, wrzeszcz, "Grunwaldzka 10", "80-233", "Gdańsk", null,
                LocalDate.of(2026, 12, 5), OknoOdbioru.OKNO_08_10, 2, null, TERAZ));

        przypisywanie.przypisz(z.getId(), kurier.getId(), null, null);

        assertThat(powiadomienia.liczbaNieprzeczytanych("anna@example.com")).isEqualTo(1);
        assertThat(powiadomienia.liczbaNieprzeczytanych("marek@example.com")).isEqualTo(1);

        mvc.perform(get("/powiadomienia").with(user("anna@example.com").roles("KLIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("przypisano kuriera (Marek)")));
    }

    @Test
    void oznaczeniePojedynczegoPrzeczytanegoPrzekierowujeNaLinkIIzolujeInnych() throws Exception {
        Powiadomienie p = powiadomienia.wyslij("anna@example.com", "Zlecenie rozliczone!", "/klient/historia");

        // inny użytkownik nie może oznaczyć cudzego powiadomienia
        mvc.perform(post("/powiadomienia/" + p.getId() + "/przeczytaj")
                        .with(user("obcy@example.com").roles("KLIENT")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/powiadomienia"));
        assertThat(powiadomienia.liczbaNieprzeczytanych("anna@example.com")).isEqualTo(1);

        // właściciel oznacza jako przeczytane i trafia pod link
        mvc.perform(post("/powiadomienia/" + p.getId() + "/przeczytaj")
                        .with(user("anna@example.com").roles("KLIENT")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/klient/historia"));
        assertThat(powiadomienia.liczbaNieprzeczytanych("anna@example.com")).isZero();
    }

    @Test
    void oznaczWszystkieJakoPrzeczytaneZerujeLicznik() throws Exception {
        powiadomienia.wyslij("anna@example.com", "Powiadomienie 1", "/klient");
        powiadomienia.wyslij("anna@example.com", "Powiadomienie 2", "/klient/historia");
        assertThat(powiadomienia.liczbaNieprzeczytanych("anna@example.com")).isEqualTo(2);

        mvc.perform(post("/powiadomienia/przeczytaj-wszystkie")
                        .with(user("anna@example.com").roles("KLIENT")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/powiadomienia"));

        assertThat(powiadomienia.liczbaNieprzeczytanych("anna@example.com")).isZero();
    }

    @Test
    void anulowaniePrzypisanegoZleceniaPowiadamiaAdminaIKuriera() {
        konta.save(new Konto("admin@example.com", "hash", "Ola", Rola.ADMIN, TERAZ));
        Konto klient = konta.save(new Konto("anna@example.com", "hash", "Anna", Rola.KLIENT, TERAZ));
        Konto kurier = konta.save(new Konto("marek@example.com", "hash", "Marek", Rola.KURIER, TERAZ));
        Strefa wrzeszcz = strefy.save(new Strefa("Gdańsk Wrzeszcz", Set.of("80-233")));
        Zlecenie z = zlecenia.save(new Zlecenie(klient, wrzeszcz, "Grunwaldzka 10", "80-233", "Gdańsk", null,
                LocalDate.of(2026, 12, 6), OknoOdbioru.OKNO_08_10, 2, null, TERAZ));
        przypisywanie.przypisz(z.getId(), kurier.getId(), null, null);
        powiadomieniaRepo.deleteAll();

        anulowanie.anuluj(z.getId(), "anna@example.com");

        assertThat(powiadomienia.listaDla("admin@example.com"))
                .hasSize(1)
                .first().extracting(Powiadomienie::getTresc).asString().contains("Klient anulował zlecenie");
        assertThat(powiadomienia.listaDla("marek@example.com"))
                .hasSize(1)
                .first().extracting(Powiadomienie::getTresc).asString().contains("Klient anulował przypisane Ci zlecenie");
    }

    @Test
    void rezygnacjaKurieraINieudanyOdbiorPowiadamiajaAdmina() {
        konta.save(new Konto("admin@example.com", "hash", "Ola", Rola.ADMIN, TERAZ));
        Konto klient = konta.save(new Konto("anna@example.com", "hash", "Anna", Rola.KLIENT, TERAZ));
        Konto kurier = konta.save(new Konto("marek@example.com", "hash", "Marek", Rola.KURIER, TERAZ));
        Strefa wrzeszcz = strefy.save(new Strefa("Gdańsk Wrzeszcz", Set.of("80-233")));

        Zlecenie z1 = zlecenia.save(new Zlecenie(klient, wrzeszcz, "Grunwaldzka 10", "80-233", "Gdańsk", null,
                LocalDate.of(2026, 12, 6), OknoOdbioru.OKNO_08_10, 2, null, TERAZ));
        przypisywanie.przypisz(z1.getId(), kurier.getId(), null, null);
        powiadomieniaRepo.deleteAll();

        wolneZlecenia.zrezygnuj(z1.getId(), "marek@example.com");
        assertThat(powiadomienia.listaDla("admin@example.com"))
                .hasSize(1)
                .first().extracting(Powiadomienie::getTresc).asString().contains("zrezygnował ze zlecenia");

        Zlecenie z2 = zlecenia.save(new Zlecenie(klient, wrzeszcz, "Grunwaldzka 12", "80-233", "Gdańsk", null,
                LocalDate.of(2026, 12, 6), OknoOdbioru.OKNO_10_12, 2, null, TERAZ));
        przypisywanie.przypisz(z2.getId(), kurier.getId(), null, null);
        powiadomieniaRepo.deleteAll();

        odbior.nieodebrane(z2.getId(), "marek@example.com", PowodNieodebrania.BRAK_KLIENTA);
        assertThat(powiadomienia.listaDla("admin@example.com"))
                .hasSize(1)
                .first().extracting(Powiadomienie::getTresc).asString().contains("Kurier nie odebrał zlecenia");
        assertThat(powiadomienia.listaDla("anna@example.com"))
                .hasSize(1)
                .first().extracting(Powiadomienie::getTresc).asString().contains("Nie udało się odebrać zlecenia");
    }
}
