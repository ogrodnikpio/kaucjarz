package pl.kaucjarz.seed;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.rozliczenie.Cennik;
import pl.kaucjarz.rozliczenie.CennikRepository;
import pl.kaucjarz.rozliczenie.FormularzPrzeliczenia;
import pl.kaucjarz.rozliczenie.Fundacja;
import pl.kaucjarz.rozliczenie.FundacjaRepository;
import pl.kaucjarz.rozliczenie.ModelProwizji;
import pl.kaucjarz.rozliczenie.OperacjaSaldaRepository;
import pl.kaucjarz.rozliczenie.CennikService;
import pl.kaucjarz.rozliczenie.OperacjaKurieraRepository;
import pl.kaucjarz.rozliczenie.PrzeliczenieService;
import pl.kaucjarz.rozliczenie.PunktZwrotuService;
import pl.kaucjarz.rozliczenie.StawkaKuriera;
import pl.kaucjarz.rozliczenie.StawkaKurieraRepository;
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
 * Dane demo do prezentacji (sekcja 6). Konta kuriera i admina powstają tylko tutaj (Z-7).
 * Dane są fikcyjne (domena .demo nie istnieje). Uruchamia się przy każdym starcie,
 * ale dodaje tylko konta, których jeszcze nie ma.
 */
@Component
public class DaneDemo implements ApplicationRunner {

    public static final String HASLO_DEMO = "demo1234";

    private static final Logger log = LoggerFactory.getLogger(DaneDemo.class);

    private final KontoRepository konta;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final StrefaRepository strefy;
    private final ZlecenieRepository zlecenia;
    private final CennikRepository cenniki;
    private final WorekRepository worki;
    private final OperacjaSaldaRepository operacje;
    private final PrzeliczenieService przeliczenie;
    private final FundacjaRepository fundacje;
    private final KodyWorkowService kody;
    private final StawkaKurieraRepository stawkiKuriera;
    private final OperacjaKurieraRepository operacjeKuriera;
    private final PunktZwrotuService punktZwrotu;

    public DaneDemo(KontoRepository konta, PasswordEncoder passwordEncoder, Clock clock,
                    StrefaRepository strefy, ZlecenieRepository zlecenia, CennikRepository cenniki,
                    WorekRepository worki, OperacjaSaldaRepository operacje, PrzeliczenieService przeliczenie,
                    FundacjaRepository fundacje, KodyWorkowService kody, StawkaKurieraRepository stawkiKuriera,
                    OperacjaKurieraRepository operacjeKuriera, PunktZwrotuService punktZwrotu) {
        this.stawkiKuriera = stawkiKuriera;
        this.operacjeKuriera = operacjeKuriera;
        this.punktZwrotu = punktZwrotu;
        this.fundacje = fundacje;
        this.kody = kody;
        this.cenniki = cenniki;
        this.worki = worki;
        this.operacje = operacje;
        this.przeliczenie = przeliczenie;
        this.konta = konta;
        this.strefy = strefy;
        this.zlecenia = zlecenia;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        dodajJesliBrak("admin@kaucjarz.demo", "Ola", Rola.ADMIN);
        dodajJesliBrak("kurier@kaucjarz.demo", "Marek", Rola.KURIER);
        dodajJesliBrak("kurier2@kaucjarz.demo", "Kasia", Rola.KURIER);   // do pokazania zmiany kuriera (US-ADM-01 KA3)
        dodajJesliBrak("klient@kaucjarz.demo", "Anna", Rola.KLIENT);
        dodajJesliBrak("klient2@kaucjarz.demo", "Tomasz", Rola.KLIENT);   // jego zlecenia są w kursach kuriera
        dodajFirmeDemoJesliBrak();   // US-B2B-01: przykładowe konto firmowe do prezentacji

        // Strefy obsługi [Z-4]: przykładowe kody pocztowe trzech dzielnic Gdańska (do prezentacji,
        // nie jest to pełna lista kodów tych dzielnic). Kod do sprawdzenia na pokazie: 80-233.
        dodajStrefeJesliBrak("Gdańsk Wrzeszcz",
                Set.of("80-208", "80-209", "80-210", "80-211", "80-233", "80-234", "80-243", "80-244"));
        dodajStrefeJesliBrak("Gdańsk Oliwa",
                Set.of("80-308", "80-309", "80-313", "80-318", "80-330"));
        dodajStrefeJesliBrak("Gdańsk Przymorze",
                Set.of("80-336", "80-356", "80-358", "80-365", "80-366"));

        // US-KUR-03: dzielnice kurierów demo (Marek jeździ w dwóch, żeby było widać kilka dzielnic)
        dodajStrefyKurieraJesliBrak("kurier@kaucjarz.demo", Set.of("Gdańsk Oliwa", "Gdańsk Przymorze"));
        dodajStrefyKurieraJesliBrak("kurier2@kaucjarz.demo", Set.of("Gdańsk Wrzeszcz"));

        // Cennik startowy [Z-2]: 0,10 zł za przyjętą sztukę
        if (cenniki.count() == 0) {
            cenniki.save(new Cennik(ModelProwizji.STALA_ZA_SZTUKE, PrzeliczenieService.DOMYSLNA_STAWKA_GROSZY,
                    Instant.now(clock)));
            log.info("Dane demo: cennik 0,10 zł/szt.");
        }

        // Fundacje do darowizn (US-B2C-06): nazwy fikcyjne, bez prawdziwych organizacji
        dodajFundacjeJesliBrak("Fundacja Zielone Podwórko", "Zieleń i ławki na osiedlach Trójmiasta");
        dodajFundacjeJesliBrak("Fundacja Ciepła Miska", "Karma i opieka dla schronisk dla zwierząt");
        dodajFundacjeJesliBrak("Fundacja Czysta Zatoka", "Sprzątanie plaż i edukacja o recyklingu");

        dodajZleceniaDemoJesliBrak();
        dodajKursyNaDzisJesliBrak();
        dodajWolneZleceniaJesliBrak();
        dodajRozliczenieDemoJesliBrak();
        dodajWorkiDoHubaJesliBrak();
        dodajZapisanyAdresJesliBrak();

        // US-ADM-04: stawka kuriera w punkcie zwrotu 0,05 zł/szt.
        if (stawkiKuriera.count() == 0) {
            stawkiKuriera.save(new StawkaKuriera(CennikService.DOMYSLNA_STAWKA_KURIERA_GROSZY, Instant.now(clock)));
            log.info("Dane demo: stawka kuriera 0,05 zł/szt.");
        }
        dodajPunktZwrotuDemoJesliBrak();
    }

    /**
     * US-KUR-04 i US-ADM-04 na pokaz:
     * - Kasia rozliczyła wczoraj paragon (60 PET + 30 puszek = 45,00 zł kaucji), więc admin widzi jej dług,
     * - Marek ma zlecenie odebrane wczoraj do punktu zwrotu, które czeka na paragon (pokaz formularza).
     * Kwoty liczy ten sam serwis co w aplikacji. Po rozliczeniu na pokazie restart doda nowe zlecenie do paragonu.
     */
    private void dodajPunktZwrotuDemoJesliBrak() {
        Konto tomasz = konta.findByEmail("klient2@kaucjarz.demo").orElseThrow();
        Strefa oliwa = strefy.znajdzAktywnaDlaKodu("80-309").orElseThrow();
        Instant wczoraj = Instant.now(clock).minus(Duration.ofDays(1));
        LocalDate dzienWczoraj = LocalDate.now(clock).minusDays(1);

        if (operacjeKuriera.count() == 0) {
            Konto kasia = konta.findByEmail("kurier2@kaucjarz.demo").orElseThrow();
            Zlecenie z = odebraneDoPunktu(tomasz, kasia, oliwa, "Kołobrzeska 20/3", dzienWczoraj,
                    OknoOdbioru.OKNO_10_12, wczoraj);
            punktZwrotu.zapiszRozliczenie(z, 60, 30, 0, "paragon-butelkomat-demo.jpg");
            log.info("Dane demo: paragon z punktu zwrotu dla {} (kurier {})", z.getNumer(), kasia.getEmail());
        }
        String marekEmail = "kurier@kaucjarz.demo";
        if (punktZwrotu.doRozliczenia(marekEmail).isEmpty()) {
            Konto marek = konta.findByEmail(marekEmail).orElseThrow();
            Zlecenie z = odebraneDoPunktu(tomasz, marek, oliwa, "Pomorska 12/7", dzienWczoraj,
                    OknoOdbioru.OKNO_16_18, wczoraj);
            log.info("Dane demo: zlecenie {} czeka na paragon kuriera {}", z.getNumer(), marekEmail);
        }
    }

    private Zlecenie odebraneDoPunktu(Konto klient, Konto kurier, Strefa strefa, String ulica, LocalDate dzien,
                                     OknoOdbioru okno, Instant kiedy) {
        Zlecenie z = new Zlecenie(klient, strefa, ulica, "80-309", "Gdańsk", null, dzien, okno, 2, 90,
                kiedy.minus(Duration.ofDays(1)));
        z.przypiszKurieraDemo(kurier);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, kiedy.minus(Duration.ofHours(12)), null);
        z.odebranoDemo(CelDostawy.PUNKT_ZWROTU, kiedy);
        zlecenia.save(z);
        kody.nadajKody(z).forEach(w -> w.oznaczOdebrany(null));
        return z;
    }

    /**
     * US-ADM-02 KA1 na pokaz: dwa zlecenia Tomasza odebrane wczoraj przez Marka i przywiezione do huba,
     * żeby operator od razu widział worki do kliknięcia (bez wpisywania kodów):
     * - Przymorze, 3 worki, jeden z notatką kuriera, żaden jeszcze nieprzeliczony,
     * - Oliwa, 2 worki, pierwszy już przeliczony (✓), drugi czeka.
     * Gdy na pokazie wszystko zostanie rozliczone, restart doda nowe zlecenia do huba.
     */
    private void dodajWorkiDoHubaJesliBrak() {
        boolean cosCzeka = zlecenia.dlaAdmina(List.of(StatusZlecenia.ODEBRANE, StatusZlecenia.PRZELICZONE), null)
                .stream().anyMatch(z -> !z.isDoPunktuZwrotu());
        if (cosCzeka) {
            return;
        }
        Konto tomasz = konta.findByEmail("klient2@kaucjarz.demo").orElseThrow();
        Konto marek = konta.findByEmail("kurier@kaucjarz.demo").orElseThrow();
        Strefa przymorze = strefy.znajdzAktywnaDlaKodu("80-366").orElseThrow();
        Strefa oliwa = strefy.znajdzAktywnaDlaKodu("80-309").orElseThrow();
        Instant wczoraj = Instant.now(clock).minus(Duration.ofDays(1));
        LocalDate dzienWczoraj = LocalDate.now(clock).minusDays(1);

        List<Worek> pierwsze = odebraneDoHuba(new Zlecenie(tomasz, przymorze, "Obrońców Wybrzeża 5/12", "80-366",
                "Gdańsk", "domofon 12, 4 piętro", dzienWczoraj, OknoOdbioru.OKNO_12_14, 3, 120,
                wczoraj.minus(Duration.ofDays(1))), marek, wczoraj);
        pierwsze.get(1).oznaczOdebrany("worek przepełniony, rozdarty u góry");

        List<Worek> drugie = odebraneDoHuba(new Zlecenie(tomasz, oliwa, "Bażyńskiego 8", "80-309", "Gdańsk",
                null, dzienWczoraj, OknoOdbioru.OKNO_16_18, 2, 80, wczoraj.minus(Duration.ofDays(1))), marek, wczoraj);
        przeliczenie.zapiszWynik(drugie.get(0).getKod(), wynik(30, 12, 0, 2, 0));
        log.info("Dane demo: 2 zlecenia z workami czekają w hubie");
    }

    private List<Worek> odebraneDoHuba(Zlecenie z, Konto kurier, Instant kiedy) {
        z.przypiszKurieraDemo(kurier);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, kiedy.minus(Duration.ofHours(12)), null);
        z.odebranoDemo(CelDostawy.HUB, kiedy);
        zlecenia.save(z);
        List<Worek> w = kody.nadajKody(z);   // Z-6
        w.forEach(worek -> worek.oznaczOdebrany(null));
        return w;
    }

    /**
     * US-B2C-10: Anna ma zapamiętany adres (ten sam co w jej zleceniach), żeby na pokazie formularz
     * „Zamów odbiór” był od razu uzupełniony. Tomasz nie ma adresu: na nim widać pierwsze zamówienie.
     * Po usunięciu adresu na pokazie restart aplikacji przywraca go, co ułatwia powtórkę demo.
     */
    private void dodajZapisanyAdresJesliBrak() {
        Konto anna = konta.findByEmail("klient@kaucjarz.demo").orElseThrow();
        if (anna.maZapisanyAdres()) {
            return;
        }
        anna.zapamietajAdres("Grunwaldzka 10/4", "80-233", "Gdańsk", "3 piętro, domofon 14");
        konta.save(anna);
        log.info("Dane demo: zapisany adres dla {}", anna.getEmail());
    }

    /**
     * Rozliczone zlecenie Anny sprzed 2 dni (US-B2C-05), żeby saldo na pulpicie nie było zerowe.
     * Przechodzi przez prawdziwy PrzeliczenieService, więc kwoty liczy ten sam kod co w hubie:
     * 40 PET + 20 puszek + 5 szkła, 2 odrzucone -> 28,50 zł netto.
     */
    private void dodajRozliczenieDemoJesliBrak() {
        String email = "klient@kaucjarz.demo";
        if (operacje.existsByKlientEmail(email)) {
            return;
        }
        Konto anna = konta.findByEmail(email).orElseThrow();
        Konto marek = konta.findByEmail("kurier@kaucjarz.demo").orElseThrow();
        Strefa wrzeszcz = strefy.znajdzAktywnaDlaKodu("80-233").orElseThrow();
        Instant dwaDniTemu = Instant.now(clock).minus(Duration.ofDays(2));

        Zlecenie z = new Zlecenie(anna, wrzeszcz, "Grunwaldzka 10/4", "80-233", "Gdańsk", "3 piętro, domofon 14",
                LocalDate.now(clock).minusDays(2), OknoOdbioru.OKNO_12_14, 2, 60, dwaDniTemu.minus(Duration.ofDays(2)));
        z.przypiszKurieraDemo(marek);
        z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, dwaDniTemu.minus(Duration.ofDays(1)), null);
        z.ustawStatusDemo(StatusZlecenia.ODEBRANE, dwaDniTemu, null);
        zlecenia.save(z);
        List<Worek> w = kody.nadajKody(z);   // Z-6: kody nadane jak przy zwykłym zamówieniu
        w.forEach(worek -> worek.oznaczOdebrany(null));   // kurier zabrał oba worki

        przeliczenie.zapiszWynik(w.get(0).getKod(), wynik(25, 20, 0, 1, 1));
        przeliczenie.zapiszWynik(w.get(1).getKod(), wynik(15, 0, 5, 0, 0));
        przeliczenie.zatwierdz(z.getId());
        log.info("Dane demo: rozliczone zlecenie {} dla {} (28,50 zł na saldzie)", z.getNumer(), email);
    }

    private void dodajFundacjeJesliBrak(String nazwa, String opis) {
        if (!fundacje.existsByNazwa(nazwa)) {
            fundacje.save(new Fundacja(nazwa, opis));
        }
    }

    private static FormularzPrzeliczenia wynik(int pet, int puszki, int szklo, int bezZnaku, int zgniecione) {
        FormularzPrzeliczenia f = new FormularzPrzeliczenia();
        f.setPet(pet);
        f.setPuszki(puszki);
        f.setSzklo(szklo);
        f.setBezZnaku(bezZnaku);
        f.setZgniecione(zgniecione);
        return f;
    }

    /**
     * Kursy Marka na dziś (US-KUR-01, uwaga w wymaganiach: „dziś” względem daty uruchomienia).
     * Przy starcie w nowym dniu powstają nowe kursy, więc na prezentacji lista nigdy nie jest pusta.
     * Zlecenia są klienta Tomasza, żeby nie mieszać ich z listą Anny.
     */
    private void dodajKursyNaDzisJesliBrak() {
        LocalDate dzis = LocalDate.now(clock);
        String kurierEmail = "kurier@kaucjarz.demo";
        if (zlecenia.existsByKurierEmailAndDataOdbioru(kurierEmail, dzis)) {
            return;
        }
        Konto marek = konta.findByEmail(kurierEmail).orElseThrow();
        Konto tomasz = konta.findByEmail("klient2@kaucjarz.demo").orElseThrow();
        Strefa oliwa = strefy.znajdzAktywnaDlaKodu("80-309").orElseThrow();
        Strefa przymorze = strefy.znajdzAktywnaDlaKodu("80-366").orElseThrow();
        Instant wczoraj = Instant.now(clock).minus(Duration.ofDays(1));

        Zlecenie[] kursy = {
            new Zlecenie(tomasz, przymorze, "Obrońców Wybrzeża 5/12", "80-366", "Gdańsk", "domofon 12, 4 piętro",
                    dzis, OknoOdbioru.OKNO_14_16, 2, 100, wczoraj),
            new Zlecenie(tomasz, oliwa, "Bażyńskiego 8", "80-309", "Gdańsk", "portiernia, zostawić przy wejściu B",
                    dzis, OknoOdbioru.OKNO_08_10, 4, null, wczoraj),
            new Zlecenie(tomasz, oliwa, "Opata Jacka Rybińskiego 3/1", "80-309", "Gdańsk", null,
                    dzis, OknoOdbioru.OKNO_10_12, 1, 40, wczoraj),
        };
        for (Zlecenie z : kursy) {
            z.ustawStatusDemo(StatusZlecenia.PRZYPISANE, wczoraj, null);
            z.przypiszKurieraDemo(marek);
            zlecenia.save(z);
            kody.nadajKody(z);   // Z-6
        }
        log.info("Dane demo: utworzono {} kursy na {} dla {}", kursy.length, dzis, kurierEmail);
    }

    /**
     * Wolne zlecenia Tomasza (US-KUR-05) w trzech strefach i różnych dniach, żeby na pokazie było co filtrować
     * i brać. Razem z dwoma zamówieniami Anny daje to 6 wolnych zleceń. Gdy Tomasz nie ma już żadnego wolnego
     * zlecenia (np. wszystkie wzięte na pokazie), restart dodaje nowe.
     */
    private void dodajWolneZleceniaJesliBrak() {
        String email = "klient2@kaucjarz.demo";
        LocalDate dzis = LocalDate.now(clock);
        boolean maWolne = zlecenia.wolne(dzis, null, null, null).stream()
                .anyMatch(z -> z.getKlient().getEmail().equals(email));
        if (maWolne) {
            return;
        }
        Konto tomasz = konta.findByEmail(email).orElseThrow();
        Strefa wrzeszcz = strefy.znajdzAktywnaDlaKodu("80-243").orElseThrow();
        Strefa oliwa = strefy.znajdzAktywnaDlaKodu("80-313").orElseThrow();
        Strefa przymorze = strefy.znajdzAktywnaDlaKodu("80-356").orElseThrow();
        Instant teraz = Instant.now(clock);

        Zlecenie[] wolne = {
            new Zlecenie(tomasz, przymorze, "Chłopska 41/7", "80-356", "Gdańsk", "domofon 7",
                    dzis.plusDays(1), OknoOdbioru.OKNO_12_14, 3, 120, teraz.minus(Duration.ofHours(3))),
            new Zlecenie(tomasz, oliwa, "Polanki 18", "80-313", "Gdańsk", "furtka od podwórza",
                    dzis.plusDays(2), OknoOdbioru.OKNO_18_20, 1, 40, teraz.minus(Duration.ofHours(2))),
            new Zlecenie(tomasz, wrzeszcz, "Jaśkowa Dolina 15/3", "80-243", "Gdańsk", null,
                    dzis.plusDays(2), OknoOdbioru.OKNO_08_10, 2, null, teraz.minus(Duration.ofHours(1))),
            new Zlecenie(tomasz, przymorze, "Piastowska 100/12", "80-336", "Gdańsk", "10 piętro, winda",
                    dzis.plusDays(4), OknoOdbioru.OKNO_16_18, 5, 250, teraz.minus(Duration.ofMinutes(30))),
        };
        for (Zlecenie z : wolne) {
            kody.nadajKody(zlecenia.save(z));   // Z-6
        }
        log.info("Dane demo: {} wolne zlecenia do wzięcia przez kurierów", wolne.length);
    }

    /**
     * Zlecenia klientki demo (US-B2C-04, US-B2C-08), z datami liczonymi od dnia uruchomienia:
     * jedno na jutro (anulowanie możliwe tylko do dziś 20:00), jedno za 3 dni i jedno anulowane.
     */
    private void dodajZleceniaDemoJesliBrak() {
        String email = "klient@kaucjarz.demo";
        if (zlecenia.existsByKlientEmail(email)) {
            return;
        }
        Konto anna = konta.findByEmail(email).orElseThrow();
        Strefa wrzeszcz = strefy.znajdzAktywnaDlaKodu("80-233").orElseThrow();
        Instant teraz = Instant.now(clock);
        LocalDate dzis = LocalDate.now(clock);

        Zlecenie anulowane = new Zlecenie(anna, wrzeszcz, "Grunwaldzka 10/4", "80-233", "Gdańsk", null,
                dzis.plusDays(5), OknoOdbioru.OKNO_16_18, 1, null, teraz.minus(Duration.ofDays(2)));
        anulowane.ustawStatusDemo(StatusZlecenia.ANULOWANE, teraz.minus(Duration.ofDays(1)), null);
        kody.nadajKody(zlecenia.save(anulowane));   // Z-6: każde zlecenie ma kody worków
        kody.nadajKody(zlecenia.save(new Zlecenie(anna, wrzeszcz, "Grunwaldzka 10/4", "80-233", "Gdańsk",
                "3 piętro, domofon 14", dzis.plusDays(3), OknoOdbioru.OKNO_10_12, 3, 150,
                teraz.minus(Duration.ofHours(5)))));
        kody.nadajKody(zlecenia.save(new Zlecenie(anna, wrzeszcz, "Grunwaldzka 10/4", "80-233", "Gdańsk",
                "3 piętro, domofon 14", dzis.plusDays(1), OknoOdbioru.OKNO_08_10, 2, null,
                teraz.minus(Duration.ofHours(1)))));
        log.info("Dane demo: utworzono 3 zlecenia dla {}", email);
    }

    private void dodajStrefeJesliBrak(String nazwa, Set<String> kody) {
        if (strefy.existsByNazwa(nazwa)) {
            return;
        }
        strefy.save(new Strefa(nazwa, kody));
        log.info("Dane demo: utworzono strefę {} ({} kodów)", nazwa, kody.size());
    }

    private void dodajStrefyKurieraJesliBrak(String email, Set<String> nazwy) {
        konta.findByEmail(email)
                .filter(k -> k.getStrefyKuriera().isEmpty())
                .ifPresent(k -> {
                    k.dodajStrefyKuriera(nazwy);
                    log.info("Dane demo: dzielnice kuriera {}: {}", email, k.getStrefyKurieraTekst());
                });
    }

    private void dodajJesliBrak(String email, String imie, Rola rola) {
        if (konta.existsByEmail(email)) {
            return;
        }
        konta.save(new Konto(email, passwordEncoder.encode(HASLO_DEMO), imie, rola, Instant.now(clock)));
        log.info("Dane demo: utworzono konto {} ({}), hasło: {}", email, rola, HASLO_DEMO);
    }

    /** US-B2B-01: przykładowe konto firmowe z danymi do faktury i zapisanym adresem odbioru. */
    private void dodajFirmeDemoJesliBrak() {
        String email = "firma@kaucjarz.demo";
        if (konta.existsByEmail(email)) {
            return;
        }
        Konto firma = Konto.firmowe(email, passwordEncoder.encode(HASLO_DEMO), "Kamil",
                "Kawiarnia Fala Sp. z o.o.", "5830001122", "ul. Grunwaldzka 100, 80-244 Gdańsk",
                Instant.now(clock));
        firma.zapamietajAdres("Grunwaldzka 100", "80-244", "Gdańsk", "Wejście od zaplecza, kod do bramy 1234");
        konta.save(firma);
        log.info("Dane demo: utworzono konto firmowe {} (B2B), hasło: {}", email, HASLO_DEMO);
    }
}
