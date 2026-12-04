package pl.kaucjarz.strefa;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sprawdzanie, czy obsługujemy kod pocztowy (US-B2C-03).
 * Z tej samej metody korzysta formularz zamówienia (US-B2C-02 KA6).
 */
@Service
@Transactional(readOnly = true)
public class StrefaService {

    /** Format polskiego kodu pocztowego: dwie cyfry, myślnik, trzy cyfry. */
    public static final Pattern FORMAT_KODU = Pattern.compile("\\d{2}-\\d{3}");

    public static final String KOMUNIKAT_POZA_STREFA = "Jeszcze tu nie działamy";

    private final StrefaRepository strefy;

    public StrefaService(StrefaRepository strefy) {
        this.strefy = strefy;
    }

    public static boolean poprawnyFormat(String kod) {
        return kod != null && FORMAT_KODU.matcher(kod.trim()).matches();
    }

    /** Aktywna strefa dla kodu; pusto, gdy kod jest spoza stref lub strefa wyłączona. */
    public Optional<Strefa> strefaDlaKodu(String kod) {
        if (!poprawnyFormat(kod)) {
            return Optional.empty();
        }
        return strefy.znajdzAktywnaDlaKodu(kod.trim());
    }

    /** Nazwy obsługiwanych dzielnic, do komunikatu „Jeszcze tu nie działamy” (KA2). */
    public List<String> nazwyAktywnychStref() {
        return strefy.findByAktywnaTrueOrderByNazwa().stream().map(Strefa::getNazwa).toList();
    }
}
