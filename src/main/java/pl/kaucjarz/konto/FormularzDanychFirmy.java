package pl.kaucjarz.konto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Formularz edycji danych firmy do faktury w panelu klienta (US-B2B-01).
 */
public class FormularzDanychFirmy {

    @NotBlank(message = "Podaj nazwę firmy")
    @Size(max = 120, message = "Nazwa firmy może mieć najwyżej 120 znaków")
    private String nazwaFirmy;

    @NotBlank(message = "Podaj NIP")
    @Size(max = 20, message = "NIP jest za długi")
    private String nip;

    @NotBlank(message = "Podaj adres do faktury")
    @Size(max = 200, message = "Adres do faktury może mieć najwyżej 200 znaków")
    private String adresFaktury;

    public static FormularzDanychFirmy zKonta(Konto konto) {
        FormularzDanychFirmy f = new FormularzDanychFirmy();
        f.nazwaFirmy = konto.getNazwaFirmy();
        f.nip = konto.getNipSformatowany();
        f.adresFaktury = konto.getAdresFaktury();
        return f;
    }

    @AssertTrue(message = "NIP musi składać się z 10 cyfr")
    public boolean isNipPoprawny() {
        if (nip == null || nip.isBlank()) {
            return true;
        }
        return FormularzRejestracjiFirmy.normalizujNip(nip).matches("\\d{10}");
    }

    public String getNazwaFirmy() { return nazwaFirmy; }
    public void setNazwaFirmy(String nazwaFirmy) { this.nazwaFirmy = nazwaFirmy == null ? null : nazwaFirmy.trim(); }
    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip == null ? null : nip.trim(); }
    public String getAdresFaktury() { return adresFaktury; }
    public void setAdresFaktury(String adresFaktury) { this.adresFaktury = adresFaktury == null ? null : adresFaktury.trim(); }
}
