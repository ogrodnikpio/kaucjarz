package pl.kaucjarz.konto;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logika zakładania konta klienta (US-B2C-01 KA1, KA2, KA6).
 * Rola jest zawsze KLIENT: kurierów i admina nie da się zarejestrować (Z-7).
 */
@Service
public class RejestracjaService {

    private final KontoRepository konta;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public RejestracjaService(KontoRepository konta, PasswordEncoder passwordEncoder, Clock clock) {
        this.konta = konta;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public Konto zarejestrujKlienta(FormularzRejestracji formularz) {
        String email = normalizujEmail(formularz.getEmail());
        if (konta.existsByEmail(email)) {
            throw new EmailZajetyException(email);
        }
        Konto konto = new Konto(
                email,
                passwordEncoder.encode(formularz.getHaslo()),   // KA6: tylko hash
                formularz.getImie().trim(),
                Rola.KLIENT,
                Instant.now(clock));
        try {
            return konta.saveAndFlush(konto);
        } catch (DataIntegrityViolationException e) {
            // dwa zgłoszenia na ten sam e-mail w tej samej chwili: chroni nas unikalny indeks w bazie
            throw new EmailZajetyException(email);
        }
    }

    /**
     * US-KUR-03 KA1, KA2: zgłoszenie kandydata na kuriera. Konto powstaje nieaktywne (Z-7).
     * Dzielnice sprawdza kontroler (muszą być na liście aktywnych stref); powtórzenia zapisujemy raz.
     */
    @Transactional
    public Konto zglosKuriera(FormularzZgloszeniaKuriera f) {
        String email = normalizujEmail(f.getEmail());
        if (konta.existsByEmail(email)) {
            throw new EmailZajetyException(email);
        }
        Konto konto = Konto.kandydatNaKuriera(email, passwordEncoder.encode(f.getHaslo()), f.getImie().trim(),
                new java.util.LinkedHashSet<>(f.getStrefy()), Instant.now(clock));
        try {
            return konta.saveAndFlush(konto);
        } catch (DataIntegrityViolationException e) {
            throw new EmailZajetyException(email);
        }
    }

    /**
     * US-B2B-01: rejestracja konta firmowego (rola KLIENT z danymi do faktury).
     */
    @Transactional
    public Konto zarejestrujFirme(FormularzRejestracjiFirmy f) {
        String email = normalizujEmail(f.getEmail());
        if (konta.existsByEmail(email)) {
            throw new EmailZajetyException(email);
        }
        Konto konto = Konto.firmowe(
                email,
                passwordEncoder.encode(f.getHaslo()),
                f.getImie().trim(),
                f.getNazwaFirmy().trim(),
                FormularzRejestracjiFirmy.normalizujNip(f.getNip()),
                f.getAdresFaktury().trim(),
                Instant.now(clock));
        try {
            return konta.saveAndFlush(konto);
        } catch (DataIntegrityViolationException e) {
            throw new EmailZajetyException(email);
        }
    }

    /** US-B2B-01: aktualizacja (lub dodanie) danych firmy na istniejącym koncie klienta. */
    @Transactional
    public Konto zapiszDaneFirmy(String emailKlienta, FormularzDanychFirmy f) {
        Konto konto = konta.findByEmail(emailKlienta)
                .orElseThrow(() -> new IllegalStateException("Brak konta: " + emailKlienta));
        konto.zapiszDaneFirmy(
                f.getNazwaFirmy().trim(),
                FormularzRejestracjiFirmy.normalizujNip(f.getNip()),
                f.getAdresFaktury().trim());
        return konta.save(konto);
    }

    /** "Jan@Example.com " i "jan@example.com" to ten sam adres. */
    public static String normalizujEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
