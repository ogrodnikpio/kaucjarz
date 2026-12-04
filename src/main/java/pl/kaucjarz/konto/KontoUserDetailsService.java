package pl.kaucjarz.konto;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Mówi Spring Security, jak znaleźć konto po e-mailu przy logowaniu (US-B2C-01 KA4).
 * Gdy e-maila nie ma albo hasło jest złe, użytkownik widzi ten sam ogólny komunikat.
 */
@Service
public class KontoUserDetailsService implements UserDetailsService {

    private final KontoRepository konta;

    public KontoUserDetailsService(KontoRepository konta) {
        this.konta = konta;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        Konto konto = konta.findByEmail(RejestracjaService.normalizujEmail(email))
                .orElseThrow(() -> new UsernameNotFoundException("Brak konta"));
        return User.withUsername(konto.getEmail())
                .password(konto.getHasloHash())
                .roles(konto.getRola().name())   // Spring dopisze prefiks ROLE_
                .disabled(!konto.isAktywne())    // US-KUR-03 KA3: kurier czekający na akceptację
                .build();
    }
}
