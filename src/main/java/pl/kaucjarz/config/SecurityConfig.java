package pl.kaucjarz.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import pl.kaucjarz.konto.Rola;

/**
 * Kto może wejść na który adres.
 * US-B2C-01: logowanie e-mailem i hasłem (KA4), odmowa dostępu do cudzych paneli (KA5), BCrypt (KA6).
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // strony publiczne
                .requestMatchers("/", "/rejestracja", "/rejestracja-firmy", "/zostan-kurierem", "/logowanie", "/polityka-prywatnosci", "/jak-przygotowac-worek",
                        "/webjars/**", "/css/**", "/error").permitAll()
                // konsola H2 (domyślnie dostępna tylko z tego samego komputera)
                .requestMatchers("/h2-console/**").permitAll()
                // panele według ról (KA5)
                .requestMatchers("/klient/**").hasRole(Rola.KLIENT.name())
                .requestMatchers("/kurier/**").hasRole(Rola.KURIER.name())
                .requestMatchers("/admin/**").hasRole(Rola.ADMIN.name())
                // wszystko inne: tylko zalogowani
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/logowanie")          // nasza strona zamiast domyślnej
                .usernameParameter("email")       // pole formularza nazywa się "email"
                // po zalogowaniu wracamy tam, dokąd ktoś szedł (np. do formularza zamówienia),
                // a jeśli nigdzie, to na "/", które przekierowuje do panelu roli
                .defaultSuccessUrl("/")
                // jeden ogólny komunikat (KA4); wyjątek: poprawne hasło, ale konto kuriera nieaktywne (US-KUR-03 KA3)
                .failureHandler((request, response, e) -> response.sendRedirect(request.getContextPath()
                        + (e instanceof DisabledException ? "/logowanie?nieaktywne" : "/logowanie?blad")))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/wyloguj")
                .logoutSuccessUrl("/logowanie?wylogowano"))
            // konsola H2 działa w ramkach (iframe) i nie wysyła tokenu CSRF
            .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        return http.build();
    }

    /**
     * Sprawdzanie e-maila i hasła. Domyślnie Spring sprawdza „konto wyłączone” PRZED hasłem, przez co
     * ktoś bez hasła mógłby się dowiedzieć, że dany e-mail złożył zgłoszenie. Przenosimy tę kontrolę
     * za sprawdzenie hasła: komunikat „nieaktywne” widzi tylko ktoś, kto zna hasło (US-KUR-03 KA3).
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService konta, PasswordEncoder encoder) {
        DaoAuthenticationProvider p = new DaoAuthenticationProvider(konta);
        p.setPasswordEncoder(encoder);
        p.setPreAuthenticationChecks(user -> { });
        p.setPostAuthenticationChecks(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Konto nieaktywne");
            }
        });
        return p;
    }

    /** Hasła zapisujemy wyłącznie jako hash BCrypt (US-B2C-01 KA6). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
