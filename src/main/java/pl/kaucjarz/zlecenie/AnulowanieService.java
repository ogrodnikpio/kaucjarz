package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.powiadomienie.PowiadomienieService;

/**
 * Anulowanie zlecenia przez klienta (US-B2C-08) według reguły Z-9:
 * bezpłatnie do 20:00 dnia poprzedzającego odbiór, tylko w statusie ZAMOWIONE lub PRZYPISANE.
 */
@Service
public class AnulowanieService {

    /** Godzina graniczna dnia przed odbiorem [Z-9]. */
    public static final LocalTime GODZINA_GRANICZNA = LocalTime.of(20, 0);

    private final ZlecenieRepository zlecenia;
    private final PowiadomienieService powiadomienia;
    private final Clock clock;

    public AnulowanieService(ZlecenieRepository zlecenia, PowiadomienieService powiadomienia, Clock clock) {
        this.zlecenia = zlecenia;
        this.powiadomienia = powiadomienia;
        this.clock = clock;
    }

    /** Do kiedy można anulować: dzień przed odbiorem, 20:00 (czas polski). */
    public LocalDateTime terminAnulowania(Zlecenie z) {
        return z.getDataOdbioru().minusDays(1).atTime(GODZINA_GRANICZNA);
    }

    /** Czy termin jeszcze nie minął. Dokładnie o 20:00 już nie wolno („przed 20:00”). */
    public boolean przedTerminem(Zlecenie z) {
        return LocalDateTime.now(clock).isBefore(terminAnulowania(z));
    }

    /** Czy pokazać aktywny przycisk „Anuluj zlecenie”. */
    public boolean moznaAnulowac(Zlecenie z) {
        return z.getStatus().pozwalaNaAnulowanie() && przedTerminem(z);
    }

    /**
     * Anuluje zlecenie klienta.
     * @throws AccessDeniedException gdy zlecenie nie należy do klienta (KA6)
     * @throws IllegalStateException gdy status albo termin nie pozwala (KA3, KA4)
     */
    @Transactional
    public Zlecenie anuluj(Long id, String emailKlienta) {
        Zlecenie z = zlecenia.findByIdAndKlientEmail(id, emailKlienta)
                .orElseThrow(() -> new AccessDeniedException("Nie Twoje zlecenie"));
        if (!moznaAnulowac(z)) {
            throw new IllegalStateException("Tego zlecenia nie można już anulować");
        }
        Konto przypisanyKurier = z.getKurier();
        z.anuluj(Instant.now(clock));   // KA1: status ANULOWANE + data w historii
        String termin = z.getDataOdbioru() + ", " + z.getOkno().getEtykieta();
        powiadomienia.wyslijDoAdminow(
                "Klient anulował zlecenie " + z.getNumer() + " (" + termin + ").",
                "/admin/zlecenia");
        if (przypisanyKurier != null) {
            powiadomienia.wyslij(przypisanyKurier.getEmail(),
                    "Klient anulował przypisane Ci zlecenie " + z.getNumer() + " (" + termin + ").",
                    "/kurier");
        }
        return z;                       // zapis nastąpi sam na końcu transakcji
    }
}
