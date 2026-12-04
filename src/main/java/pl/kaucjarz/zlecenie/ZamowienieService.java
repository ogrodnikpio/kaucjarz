package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefaService;

/** Składanie zamówienia odbioru (US-B2C-02). */
@Service
public class ZamowienieService {

    /** Najdalszy dzień odbioru: 7 dni od dziś [Z-5]. */
    public static final int MAKS_DNI_NAPRZOD = 7;

    private final ZlecenieRepository zlecenia;
    private final KontoRepository konta;
    private final StrefaService strefy;
    private final KodyWorkowService kody;
    private final Clock clock;

    public ZamowienieService(ZlecenieRepository zlecenia, KontoRepository konta,
                             StrefaService strefy, KodyWorkowService kody, Clock clock) {
        this.kody = kody;
        this.zlecenia = zlecenia;
        this.konta = konta;
        this.strefy = strefy;
        this.clock = clock;
    }

    /** Dni, które klient może wybrać: od jutra do 7 dni naprzód (KA3). */
    public List<LocalDate> dostepneDni() {
        LocalDate dzis = LocalDate.now(clock);
        return Stream.iterate(dzis.plusDays(1), d -> d.plusDays(1))
                .limit(MAKS_DNI_NAPRZOD)
                .toList();
    }

    /**
     * Nowy formularz dla klienta (US-B2C-02 KA1, US-B2C-10 KA2, KA7).
     * Kod z „Sprawdź strefę” wygrywa z zapisanym adresem: jeśli jest inny, nie mieszamy
     * zapisanej ulicy z nowym kodem i zostawiamy pola adresu do wpisania.
     */
    @Transactional(readOnly = true)
    public FormularzZamowienia nowyFormularz(String emailKlienta, String kodZeSprawdzenia) {
        FormularzZamowienia f = new FormularzZamowienia();
        Konto klient = konta.findByEmail(emailKlienta).orElseThrow();
        boolean innyKod = StrefaService.poprawnyFormat(kodZeSprawdzenia)
                && !kodZeSprawdzenia.trim().equals(klient.getAdresKodPocztowy());
        if (klient.maZapisanyAdres() && !innyKod) {
            f.setUlica(klient.getAdresUlica());
            f.setKodPocztowy(klient.getAdresKodPocztowy());
            f.setMiasto(klient.getAdresMiasto());
            f.setUwagiDlaKuriera(klient.getAdresUwagi());
        } else if (StrefaService.poprawnyFormat(kodZeSprawdzenia)) {
            f.setKodPocztowy(kodZeSprawdzenia.trim());
        }
        return f;
    }

    /**
     * US-B2C-10 KA5: komunikat, gdy zapisany adres jest już poza strefą (np. admin wyłączył strefę).
     * Pusto, gdy kod jest w strefie albo formularz nie ma kodu.
     */
    @Transactional(readOnly = true)
    public Optional<String> ostrzezenieOStrefie(FormularzZamowienia f) {
        if (!StrefaService.poprawnyFormat(f.getKodPocztowy())
                || strefy.strefaDlaKodu(f.getKodPocztowy()).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(komunikatPozaStrefa());
    }

    /** US-B2C-10 KA6. */
    @Transactional
    public void usunZapisanyAdres(String emailKlienta) {
        konta.findByEmail(emailKlienta).orElseThrow().usunAdres();
    }

    private String komunikatPozaStrefa() {
        return StrefaService.KOMUNIKAT_POZA_STREFA
                + ". Obsługujemy: " + String.join(", ", strefy.nazwyAktywnychStref()) + ".";
    }

    /**
     * Sprawdza reguły zależne od bazy i czasu, dopisuje błędy do formularza
     * i zapisuje zlecenie, jeśli wszystko jest w porządku.
     *
     * @return zapisane zlecenie albo pusto, gdy formularz ma błędy
     */
    @Transactional
    public Optional<Zlecenie> zamow(FormularzZamowienia f, String emailKlienta, BindingResult bledy) {
        // KA3: dzień spoza listy (np. dziś albo za 8 dni) mógł przyjść z ręcznie zmienionego formularza
        if (f.getDataOdbioru() != null && !dostepneDni().contains(f.getDataOdbioru())) {
            bledy.rejectValue("dataOdbioru", "termin", "Wybierz dzień od jutra do 7 dni naprzód");
        }
        // KA6: strefa sprawdzana tak samo jak w US-B2C-03
        Optional<Strefa> strefa = Optional.empty();
        if (!bledy.hasFieldErrors("kodPocztowy")) {
            strefa = strefy.strefaDlaKodu(f.getKodPocztowy());
            if (strefa.isEmpty()) {
                bledy.rejectValue("kodPocztowy", "pozaStrefa", komunikatPozaStrefa());
            }
        }
        if (bledy.hasErrors()) {
            return Optional.empty();
        }

        Konto klient = konta.findByEmail(emailKlienta).orElseThrow();
        String uwagi = f.getUwagiDlaKuriera() == null || f.getUwagiDlaKuriera().isBlank()
                ? null : f.getUwagiDlaKuriera();
        Zlecenie zlecenie = new Zlecenie(klient, strefa.get(), f.getUlica(), f.getKodPocztowy(),
                f.getMiasto(), uwagi, f.getDataOdbioru(), f.getOkno(),
                f.getLiczbaWorkow(), f.getSzacowanaLiczbaOpakowan(), Instant.now(clock));
        Zlecenie zapisane = zlecenia.save(zlecenie);   // KA2: status ZAMOWIONE ustawia konstruktor
        kody.nadajKody(zapisane);                      // KA2 + Z-6: kody worków od razu przy zamówieniu
        // US-B2C-10 KA1, KA3, KA4: adres zapamiętujemy tylko po udanym zamówieniu i tylko na życzenie
        if (f.isZapamietajAdres()) {
            klient.zapamietajAdres(f.getUlica(), f.getKodPocztowy(), f.getMiasto(), uwagi);
        }
        return Optional.of(zapisane);
    }
}
