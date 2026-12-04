package pl.kaucjarz.konto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dane z formularza „Załóż konto firmowe” (US-B2B-01).
 * NIP może mieć spacje lub myślniki (np. 583-000-11-22) — normalizujemy do 10 cyfr.
 */
public class FormularzRejestracjiFirmy {

    @NotBlank(message = "Podaj adres e-mail")
    @Email(message = "Podaj poprawny adres e-mail")
    @Size(max = 254, message = "Adres e-mail jest za długi")
    private String email;

    @NotBlank(message = "Podaj hasło")
    @Size(min = 8, max = 72, message = "Hasło musi mieć od 8 do 72 znaków")
    private String haslo;

    @NotBlank(message = "Podaj imię osoby kontaktowej")
    @Size(max = 50, message = "Imię może mieć najwyżej 50 znaków")
    private String imie;

    @NotBlank(message = "Podaj nazwę firmy")
    @Size(max = 120, message = "Nazwa firmy może mieć najwyżej 120 znaków")
    private String nazwaFirmy;

    @NotBlank(message = "Podaj NIP")
    @Size(max = 20, message = "NIP jest za długi")
    private String nip;

    @NotBlank(message = "Podaj adres do faktury")
    @Size(max = 200, message = "Adres do faktury może mieć najwyżej 200 znaków")
    private String adresFaktury;

    @AssertTrue(message = "Musisz zaakceptować politykę prywatności")
    private boolean zgodaPolityka;

    @AssertTrue(message = "Hasło jest za długie")
    public boolean isHasloMiesciSieWBcrypt() {
        return haslo == null || haslo.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    /** Sprawdzamy format (10 cyfr po usunięciu kresek i spacji), bez sumy kontrolnej — spójnie z MVP i demo. */
    @AssertTrue(message = "NIP musi składać się z 10 cyfr")
    public boolean isNipPoprawny() {
        if (nip == null || nip.isBlank()) {
            return true;   // puste pole łapie @NotBlank
        }
        return normalizujNip(nip).matches("\\d{10}");
    }

    public static String normalizujNip(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s-]+", "");
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim(); }
    public String getHaslo() { return haslo; }
    public void setHaslo(String haslo) { this.haslo = haslo; }
    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie == null ? null : imie.trim(); }
    public String getNazwaFirmy() { return nazwaFirmy; }
    public void setNazwaFirmy(String nazwaFirmy) { this.nazwaFirmy = nazwaFirmy == null ? null : nazwaFirmy.trim(); }
    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip == null ? null : nip.trim(); }
    public String getAdresFaktury() { return adresFaktury; }
    public void setAdresFaktury(String adresFaktury) { this.adresFaktury = adresFaktury == null ? null : adresFaktury.trim(); }
    public boolean isZgodaPolityka() { return zgodaPolityka; }
    public void setZgodaPolityka(boolean zgodaPolityka) { this.zgodaPolityka = zgodaPolityka; }
}
