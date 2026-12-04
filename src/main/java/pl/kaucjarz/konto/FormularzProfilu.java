package pl.kaucjarz.konto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formularz edycji imienia na ekranie profilu (/profil). */
public class FormularzProfilu {

    @NotBlank(message = "Podaj imię")
    @Size(max = 50, message = "Imię może mieć najwyżej 50 znaków")
    private String imie;

    public static FormularzProfilu zKonta(Konto konto) {
        FormularzProfilu f = new FormularzProfilu();
        f.imie = konto.getImie();
        return f;
    }

    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie == null ? null : imie.trim(); }
}
