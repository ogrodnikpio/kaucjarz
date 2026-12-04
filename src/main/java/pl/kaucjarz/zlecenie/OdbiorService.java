package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import pl.kaucjarz.powiadomienie.PowiadomienieService;

/** Potwierdzenie odbioru i nieudany odbiór (US-KUR-02). */
@Service
public class OdbiorService {

    private final ZlecenieRepository zlecenia;
    private final WorekRepository worki;
    private final PowiadomienieService powiadomienia;
    private final Clock clock;

    public OdbiorService(ZlecenieRepository zlecenia, WorekRepository worki,
                         PowiadomienieService powiadomienia, Clock clock) {
        this.zlecenia = zlecenia;
        this.worki = worki;
        this.powiadomienia = powiadomienia;
        this.clock = clock;
    }

    /** Zlecenie tylko, jeśli jest przypisane do tego kuriera (KA6). */
    public Zlecenie zlecenieKuriera(Long id, String emailKuriera) {
        return zlecenia.findByIdAndKurierEmail(id, emailKuriera)
                .orElseThrow(() -> new AccessDeniedException("To nie Twój kurs"));
    }

    /** Worki zlecenia w kolejności kodów, do formularza (KA1). */
    public List<Worek> workiZlecenia(Long id) {
        return worki.findByZlecenieIdOrderByKod(id);
    }

    /**
     * KA1–KA4. Błędy dopisuje do formularza; gdy są, nic nie zapisuje.
     * Pod uwagę bierzemy tylko worki tego zlecenia: wiersz z obcym id jest pomijany (KA2: worka spoza listy nie da się dodać).
     * @return true, gdy odbiór zapisano
     */
    @Transactional
    public boolean potwierdzOdbior(Long id, String emailKuriera, FormularzOdbioru f, BindingResult bledy) {
        Zlecenie z = zlecenieKuriera(id, emailKuriera);
        if (z.getStatus() != StatusZlecenia.PRZYPISANE) {
            bledy.reject("status", "To zlecenie nie czeka już na odbiór.");
            return false;
        }

        Map<Long, Worek> workiZlecenia = new HashMap<>();
        worki.findByZlecenieIdOrderByKod(id).forEach(w -> workiZlecenia.put(w.getId(), w));
        Map<Long, String> zaznaczone = new HashMap<>();   // id worka -> notatka dla huba
        for (FormularzOdbioru.WierszWorka wiersz : f.getWorki()) {
            if (wiersz.isOdebrany() && workiZlecenia.containsKey(wiersz.getId())) {
                String notatka = wiersz.getNotatka();
                zaznaczone.put(wiersz.getId(), notatka == null || notatka.isEmpty() ? null : notatka);
            }
        }

        // KA2: co najmniej jeden worek
        if (zaznaczone.isEmpty()) {
            bledy.reject("brakWorkow", "Zaznacz co najmniej jeden worek albo wybierz „Nie udało się odebrać”.");
        }
        // KA3: mniej worków niż zamówiono -> notatka obowiązkowa
        int n = zaznaczone.size();
        if (n > 0 && n != workiZlecenia.size() && (f.getNotatka() == null || f.getNotatka().isEmpty())) {
            bledy.rejectValue("notatka", "wymagana",
                    "Zamówiono " + workiZlecenia.size() + ", zabierasz " + n + ". Napisz krótko dlaczego.");
        }
        if (f.getNotatka() != null && f.getNotatka().length() > 200) {
            bledy.rejectValue("notatka", "dlugosc", "Najwyżej 200 znaków");
        }
        if (bledy.hasErrors()) {
            return false;
        }

        // KA1, KA3: zaznaczone -> odebrany (z notatką dla huba, KA4), reszta -> nieodebrany
        workiZlecenia.forEach((wid, w) -> {
            if (zaznaczone.containsKey(wid)) {
                w.oznaczOdebrany(zaznaczone.get(wid));
            } else {
                w.oznaczNieodebrany();
            }
        });
        z.potwierdzOdbior(n, f.getNotatka() == null || f.getNotatka().isEmpty() ? null : f.getNotatka(),
                f.getCel(), Instant.now(clock));   // US-KUR-04 KA1: cel hub albo punkt zwrotu
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Kurier odebrał worki ze zlecenia " + z.getNumer() + " (odebrane: " + n + ").",
                "/klient/zlecenia/" + z.getId());
        return true;
    }

    /** KA5: nieudany odbiór z powodem z listy. Zlecenie wraca do admina (US-ADM-01 KA4). */
    @Transactional
    public void nieodebrane(Long id, String emailKuriera, PowodNieodebrania powod) {
        Zlecenie z = zlecenieKuriera(id, emailKuriera);
        if (powod == null) {
            throw new IllegalArgumentException("Wybierz powód z listy");
        }
        z.oznaczNieodebrane(powod.getEtykieta(), Instant.now(clock));
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Nie udało się odebrać zlecenia " + z.getNumer() + " (" + powod.getEtykieta() + ").",
                "/klient/zlecenia/" + z.getId());
        powiadomienia.wyslijDoAdminow(
                "Kurier nie odebrał zlecenia " + z.getNumer() + " (" + powod.getEtykieta() + ") — wymaga nowego terminu.",
                "/admin/zlecenia");
    }
}
