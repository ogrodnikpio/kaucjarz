package pl.kaucjarz.strefa;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Zarządzanie strefami przez admina (US-ADM-03 KA3–KA5).
 * Błędy walidacji zgłaszamy jako IllegalArgumentException z komunikatem dla użytkownika.
 */
@Service
public class StrefyAdminService {

    private final StrefaRepository strefy;

    public StrefyAdminService(StrefaRepository strefy) {
        this.strefy = strefy;
    }

    @Transactional(readOnly = true)
    public List<Strefa> wszystkie() {
        return strefy.findAllByOrderByNazwa();
    }

    /**
     * Rozbija tekst z pola formularza na kody. Separatory: przecinek, średnik, spacja, nowa linia.
     * Rzuca wyjątek, gdy któryś kod ma zły format albo lista jest pusta.
     */
    public static Set<String> parsujKody(String tekst) {
        Set<String> kody = new LinkedHashSet<>();
        if (tekst != null) {
            for (String k : tekst.split("[\\s,;]+")) {
                if (k.isBlank()) {
                    continue;
                }
                if (!StrefaService.poprawnyFormat(k)) {
                    throw new IllegalArgumentException("Kod „" + k + "” ma zły format. Wymagany: NN-NNN, np. 80-233.");
                }
                kody.add(k);
            }
        }
        if (kody.isEmpty()) {
            throw new IllegalArgumentException("Podaj co najmniej jeden kod pocztowy.");
        }
        return kody;
    }

    /** KA3 + KA5: dodanie nowej (aktywnej) strefy. */
    @Transactional
    public Strefa dodaj(String nazwa, String kodyTekst) {
        String n = nazwa == null ? "" : nazwa.trim();
        if (n.isEmpty() || n.length() > 80) {
            throw new IllegalArgumentException("Podaj nazwę strefy (do 80 znaków).");
        }
        if (strefy.existsByNazwa(n)) {
            throw new IllegalArgumentException("Strefa o nazwie „" + n + "” już istnieje.");
        }
        Set<String> kody = parsujKody(kodyTekst);
        sprawdzKonflikt(kody, -1L);
        return strefy.save(new Strefa(n, kody));
    }

    /** KA4: wyłączenie. Istniejących zleceń nie ruszamy. */
    @Transactional
    public Strefa wylacz(Long id) {
        Strefa s = znajdz(id);
        s.wylacz();
        return s;
    }

    /** Ponowne włączenie; też pilnujemy KA5, bo w międzyczasie kod mógł trafić do innej strefy. */
    @Transactional
    public Strefa wlacz(Long id) {
        Strefa s = znajdz(id);
        sprawdzKonflikt(s.getKody(), s.getId());
        s.wlacz();
        return s;
    }

    private Strefa znajdz(Long id) {
        return strefy.findById(id).orElseThrow(() -> new IllegalArgumentException("Nie ma takiej strefy."));
    }

    private void sprawdzKonflikt(Set<String> kody, Long pomin) {
        List<String> zajete = strefy.kodyZajeteWInnychAktywnych(kody, pomin);
        if (!zajete.isEmpty()) {
            throw new IllegalArgumentException("Kody już obsługiwane przez inną aktywną strefę: "
                    + String.join(", ", zajete.stream().sorted().toList()) + ".");
        }
    }
}
