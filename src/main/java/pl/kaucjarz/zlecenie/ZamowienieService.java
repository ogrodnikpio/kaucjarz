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
                bledy.rejectValue("kodPocztowy", "pozaStrefa", StrefaService.KOMUNIKAT_POZA_STREFA
                        + ". Obsługujemy: " + String.join(", ", strefy.nazwyAktywnychStref()) + ".");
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
        return Optional.of(zapisane);
    }
}
