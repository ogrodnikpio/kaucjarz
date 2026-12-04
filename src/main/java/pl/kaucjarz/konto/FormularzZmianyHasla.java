package pl.kaucjarz.konto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formularz zmiany hasła na ekranie profilu (/profil). */
public class FormularzZmianyHasla {

    @NotBlank(message = "Podaj obecne hasło")
    private String obecneHaslo;

    @NotBlank(message = "Podaj nowe hasło")
    @Size(min = 8, max = 72, message = "Hasło musi mieć od 8 do 72 znaków")
    private String noweHaslo;

    @NotBlank(message = "Powtórz nowe hasło")
    private String powtorzHaslo;

    @AssertTrue(message = "Hasło jest za długie")
    public boolean isNoweHasloMiesciSieWBcrypt() {
        return noweHaslo == null || noweHaslo.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @AssertTrue(message = "Nowe hasło i jego powtórzenie muszą być takie same")
    public boolean isHaslaZgodne() {
        if (noweHaslo == null || noweHaslo.isBlank() || powtorzHaslo == null || powtorzHaslo.isBlank()) {
            return true;   // puste pola łapie @NotBlank
        }
        return noweHaslo.equals(powtorzHaslo);
    }

    public String getObecneHaslo() { return obecneHaslo; }
    public void setObecneHaslo(String obecneHaslo) { this.obecneHaslo = obecneHaslo; }
    public String getNoweHaslo() { return noweHaslo; }
    public void setNoweHaslo(String noweHaslo) { this.noweHaslo = noweHaslo; }
    public String getPowtorzHaslo() { return powtorzHaslo; }
    public void setPowtorzHaslo(String powtorzHaslo) { this.powtorzHaslo = powtorzHaslo; }
}
