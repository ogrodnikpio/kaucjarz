package pl.kaucjarz.rozliczenie;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

import pl.kaucjarz.powiadomienie.PowiadomienieService;
import pl.kaucjarz.zlecenie.CelDostawy;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Rozliczenie worków przez kuriera w punkcie zwrotu (Z-10, US-KUR-04).
 * Jeden zapis robi trzy rzeczy: rozliczenie zlecenia, wpływ netto na saldo klienta
 * i dług kuriera wobec firmy (brutto − udział kuriera).
 */
@Service
public class PunktZwrotuService {

    /** KA4: najwyżej 5 MB. */
    public static final long MAKS_ROZMIAR_PLIKU = 5L * 1024 * 1024;

    /** KA4: zdjęcie albo skan paragonu. */
    static final Set<String> DOZWOLONE_TYPY = Set.of("image/jpeg", "image/png", "application/pdf");

    private final ZlecenieRepository zlecenia;
    private final PrzeliczenieService przeliczenie;
    private final CennikService cennik;
    private final RozliczenieRepository rozliczenia;
    private final OperacjaSaldaRepository operacjeKlienta;
    private final OperacjaKurieraRepository operacjeKuriera;
    private final PowiadomienieService powiadomienia;
    private final Kwoty kwoty;
    private final Clock clock;

    public PunktZwrotuService(ZlecenieRepository zlecenia, PrzeliczenieService przeliczenie, CennikService cennik,
                              RozliczenieRepository rozliczenia, OperacjaSaldaRepository operacjeKlienta,
                              OperacjaKurieraRepository operacjeKuriera, PowiadomienieService powiadomienia,
                              Kwoty kwoty, Clock clock) {
        this.zlecenia = zlecenia;
        this.przeliczenie = przeliczenie;
        this.cennik = cennik;
        this.rozliczenia = rozliczenia;
        this.operacjeKlienta = operacjeKlienta;
        this.operacjeKuriera = operacjeKuriera;
        this.powiadomienia = powiadomienia;
        this.kwoty = kwoty;
        this.clock = clock;
    }

    /** KA3: zlecenia kuriera czekające na paragon, także z poprzednich dni. */
    @Transactional(readOnly = true)
    public List<Zlecenie> doRozliczenia(String emailKuriera) {
        return zlecenia.findByKurierEmailAndStatusAndCelDostawyOrderByDataOdbioruAscIdAsc(
                emailKuriera, StatusZlecenia.ODEBRANE, CelDostawy.PUNKT_ZWROTU);
    }

    /** KA7: tylko własne zlecenie kuriera. */
    @Transactional(readOnly = true)
    public Zlecenie zlecenieKuriera(Long id, String emailKuriera) {
        return zlecenia.findByIdAndKurierEmail(id, emailKuriera)
                .orElseThrow(() -> new AccessDeniedException("To nie Twój kurs"));
    }

    /** Stawka, która zostanie użyta (do podpowiedzi na formularzu). */
    public int stawkaKuriera() {
        return cennik.stawkaKuriera();
    }

    /**
     * KA4, KA5, KA7. Błędy dopisuje do formularza; gdy są, nic nie zapisuje.
     * Ze zdjęcia zapisujemy tylko nazwę pliku (mock), treść nie trafia do bazy ani na dysk.
     * @return zapisane rozliczenie albo null, gdy były błędy
     */
    @Transactional
    public Rozliczenie rozlicz(Long id, String emailKuriera, FormularzParagonu f, MultipartFile zdjecie,
                              BindingResult bledy) {
        Zlecenie z = zlecenieKuriera(id, emailKuriera);
        if (!z.czekaNaParagon()) {   // KA7: zlecenie do huba albo już rozliczone
            bledy.reject("status", "To zlecenie nie czeka na rozliczenie w punkcie zwrotu.");
            return null;
        }
        if (!bledy.hasFieldErrors() && f.getPet() + f.getPuszki() + f.getSzklo() == 0) {
            bledy.reject("zero", "Wpisz liczby sztuk z paragonu (co najmniej jedna sztuka).");
        }
        if (zdjecie == null || zdjecie.isEmpty()) {
            bledy.reject("zdjecie", "Dołącz zdjęcie paragonu.");
        } else if (!DOZWOLONE_TYPY.contains(zdjecie.getContentType())) {
            bledy.reject("zdjecie", "Zdjęcie paragonu musi być plikiem JPG, PNG albo PDF.");
        } else if (zdjecie.getSize() > MAKS_ROZMIAR_PLIKU) {
            bledy.reject("zdjecie", "Plik jest za duży (najwyżej 5 MB).");
        }
        if (bledy.hasErrors()) {
            return null;
        }
        return zapiszRozliczenie(z, f.getPet(), f.getPuszki(), f.getSzklo(), nazwaPliku(zdjecie.getOriginalFilename()));
    }

    /**
     * Zapis rozliczenia po sprawdzeniu danych (KA4). Publiczne, bo używa go też seed (DaneDemo).
     */
    @Transactional
    public Rozliczenie zapiszRozliczenie(Zlecenie z, int pet, int puszki, int szklo, String paragonPlik) {
        Cennik c = przeliczenie.aktualnyCennik();
        Wynik w = Kalkulator.policz(Map.of(TypOpakowania.PET, pet, TypOpakowania.PUSZKA, puszki,
                TypOpakowania.SZKLO, szklo), 0, c.getModel(), c.getStawka());
        int stawka = cennik.stawkaKuriera();
        long udzial = Kalkulator.udzialKuriera(w.przyjeteRazem(), stawka, w.bruttoGroszy());
        Instant teraz = Instant.now(clock);

        z.oznaczRozliczoneWPunkcie(teraz);
        Rozliczenie r = rozliczenia.save(Rozliczenie.zPunktuZwrotu(z, w, c, stawka, udzial, paragonPlik, teraz));
        // klient dostaje netto jak po hubie (decyzja Piotra: udział kuriera idzie z prowizji firmy)
        operacjeKlienta.save(new OperacjaSalda(z.getKlient(), OperacjaSalda.Typ.WPLYW_Z_ROZLICZENIA,
                w.nettoGroszy(), z, teraz));
        // kurier ma w ręku całą kaucję, zatrzymuje udział, resztę jest winny firmie
        operacjeKuriera.save(new OperacjaKuriera(z.getKurier(), OperacjaKuriera.Typ.PARAGON,
                r.getDoOddaniaGroszy(), z, teraz));
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Zlecenie " + z.getNumer() + " rozliczono w punkcie zwrotu! Wpływ na saldo: " + kwoty.zl(w.nettoGroszy()) + ".",
                "/klient/historia");
        return r;
    }

    /** Sama nazwa pliku, bez ścieżki, przycięta do kolumny. */
    static String nazwaPliku(String oryginalna) {
        if (oryginalna == null || oryginalna.isBlank()) {
            return "paragon";
        }
        String n = oryginalna.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        return n.length() > 255 ? n.substring(n.length() - 255) : n;
    }
}
