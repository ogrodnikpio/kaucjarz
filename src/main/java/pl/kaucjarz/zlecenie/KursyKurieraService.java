package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista kursów kuriera na dziś (US-KUR-01). */
@Service
@Transactional(readOnly = true)
public class KursyKurieraService {

    /**
     * Najpierw kursy do zrobienia, potem zakończone (KA3); w każdej grupie według początku okna (KA1).
     */
    static final Comparator<Zlecenie> KOLEJNOSC = Comparator
            .comparing((Zlecenie z) -> z.getStatus().zakonczonyDlaKuriera())   // false (do zrobienia) przed true
            .thenComparing(z -> z.getOkno().getOd())
            .thenComparing(Zlecenie::getId);

    private final ZlecenieRepository zlecenia;
    private final Clock clock;

    public KursyKurieraService(ZlecenieRepository zlecenia, Clock clock) {
        this.zlecenia = zlecenia;
        this.clock = clock;
    }

    public LocalDate dzis() {
        return LocalDate.now(clock);
    }

    public List<Zlecenie> kursyNaDzis(String emailKuriera) {
        return zlecenia.kursyKuriera(emailKuriera, dzis()).stream().sorted(KOLEJNOSC).toList();
    }
}
