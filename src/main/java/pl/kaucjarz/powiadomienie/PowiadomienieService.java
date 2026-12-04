package pl.kaucjarz.powiadomienie;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;

/**
 * Obsługa powiadomień w aplikacji (dzwonek w górnym menu i ekran /powiadomienia).
 */
@Service
public class PowiadomienieService {

    private final PowiadomienieRepository repo;
    private final KontoRepository konta;
    private final Clock clock;

    public PowiadomienieService(PowiadomienieRepository repo, KontoRepository konta, Clock clock) {
        this.repo = repo;
        this.konta = konta;
        this.clock = clock;
    }

    @Transactional
    public Powiadomienie wyslij(String odbiorcaEmail, String tresc, String link) {
        if (odbiorcaEmail == null || odbiorcaEmail.isBlank() || tresc == null || tresc.isBlank()) {
            return null;
        }
        return repo.save(new Powiadomienie(odbiorcaEmail, tresc, link, Instant.now(clock)));
    }

    /** Wysyła powiadomienie do wszystkich aktywnych administratorów. */
    @Transactional
    public void wyslijDoAdminow(String tresc, String link) {
        for (Konto admin : konta.aktywneWRoli(Rola.ADMIN)) {
            wyslij(admin.getEmail(), tresc, link);
        }
    }

    @Transactional(readOnly = true)
    public List<Powiadomienie> listaDla(String email) {
        return repo.findTop50ByOdbiorcaEmailOrderByUtworzonoAtDescIdDesc(email);
    }

    @Transactional(readOnly = true)
    public long liczbaNieprzeczytanych(String email) {
        return repo.countByOdbiorcaEmailAndPrzeczytaneFalse(email);
    }

    /** Oznacza pojedyncze powiadomienie jako przeczytane (tylko właściciel) i zwraca jego link, jeśli istnieje. */
    @Transactional
    public Optional<String> oznaczPrzeczytane(Long id, String email) {
        return repo.findByIdAndOdbiorcaEmail(id, email).map(p -> {
            p.oznaczPrzeczytane();
            return p.getLink();
        });
    }

    @Transactional
    public int oznaczWszystkiePrzeczytane(String email) {
        return repo.oznaczWszystkieJakoPrzeczytane(email);
    }
}
