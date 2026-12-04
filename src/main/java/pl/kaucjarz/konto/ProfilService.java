package pl.kaucjarz.konto;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Edycja danych profilu i zmiana hasła dla każdego zalogowanego użytkownika (/profil).
 */
@Service
public class ProfilService {

    private final KontoRepository konta;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(KontoRepository konta, PasswordEncoder passwordEncoder) {
        this.konta = konta;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Konto zmienImie(String email, String noweImie) {
        Konto konto = konta.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Brak konta: " + email));
        konto.zmienImie(noweImie.trim());
        return konta.save(konto);
    }

    /**
     * Zmienia hasło po weryfikacji obecnego.
     * @throws IllegalArgumentException gdy obecne hasło nie pasuje
     */
    @Transactional
    public void zmienHaslo(String email, String obecneHaslo, String noweHaslo) {
        Konto konto = konta.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Brak konta: " + email));
        if (!passwordEncoder.matches(obecneHaslo, konto.getHasloHash())) {
            throw new IllegalArgumentException("Obecne hasło jest nieprawidłowe");
        }
        konto.zmienHasloHash(passwordEncoder.encode(noweHaslo));
        konta.save(konto);
    }
}
