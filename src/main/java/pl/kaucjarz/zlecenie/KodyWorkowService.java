package pl.kaucjarz.zlecenie;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nadawanie kodów worków przy zamówieniu [Z-6], np. KW-100001, KW-100002 …
 * Kody idą po kolei od najwyższego w bazie. Unikalny indeks na kolumnie kod i tak chroni przed duplikatem.
 */
@Service
public class KodyWorkowService {

    /** Pierwszy kod w pustej bazie: KW-100001. */
    static final int PIERWSZY = 100_001;

    private final WorekRepository worki;

    public KodyWorkowService(WorekRepository worki) {
        this.worki = worki;
    }

    /** Tworzy i zapisuje tyle worków, ile zamówiono w zleceniu. */
    @Transactional
    public List<Worek> nadajKody(Zlecenie z) {
        int nastepny = worki.najwyzszyKod()
                .map(k -> Integer.parseInt(k.substring(3)) + 1)
                .orElse(PIERWSZY);
        List<Worek> nowe = new ArrayList<>();
        for (int i = 0; i < z.getLiczbaWorkow(); i++) {
            nowe.add(new Worek(String.format("KW-%06d", nastepny + i), z));
        }
        return worki.saveAll(nowe);
    }
}
