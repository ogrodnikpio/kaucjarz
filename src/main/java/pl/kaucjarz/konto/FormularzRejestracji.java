package pl.kaucjarz.konto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dane z formularza „Załóż konto” (US-B2C-01 KA1, KA3).
 * Adnotacje to reguły walidacji; komunikaty pokazują się pod polami formularza.
 */
public class FormularzRejestracji {

    @NotBlank(message = "Podaj adres e-mail")
    @Email(message = "Podaj poprawny adres e-mail")
    @Size(max = 254, message = "Adres e-mail jest za długi")
    private String email;

    @NotBlank(message = "Podaj hasło")
    @Size(min = 8, max = 72, message = "Hasło musi mieć od 8 do 72 znaków")
    private String haslo;

    @NotBlank(message = "Podaj imię")
    @Size(max = 50, message = "Imię może mieć najwyżej 50 znaków")
    private String imie;

    /** Checkbox „Akceptuję politykę prywatności” (KA3). */
    @AssertTrue(message = "Musisz zaakceptować politykę prywatności")
    private boolean zgodaPolityka;

    /**
     * BCrypt bierze pod uwagę najwyżej 72 bajty hasła. Polskie litery zajmują 2 bajty,
     * więc sprawdzamy bajty, a nie tylko znaki. Bez tego bardzo długie hasło dałoby błąd 500.
     */
    @AssertTrue(message = "Hasło jest za długie")
    public boolean isHasloMiesciSieWBcrypt() {
        return haslo == null || haslo.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public String getEmail() { return email; }
    // spacje na początku i końcu usuwamy od razu, przed walidacją
    public void setEmail(String email) { this.email = email == null ? null : email.trim(); }
    public String getHaslo() { return haslo; }
    public void setHaslo(String haslo) { this.haslo = haslo; }
    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie == null ? null : imie.trim(); }
    public boolean isZgodaPolityka() { return zgodaPolityka; }
    public void setZgodaPolityka(boolean zgodaPolityka) { this.zgodaPolityka = zgodaPolityka; }
}
