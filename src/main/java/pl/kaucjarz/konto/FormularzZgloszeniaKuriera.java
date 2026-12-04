package pl.kaucjarz.konto;

import jakarta.validation.constraints.NotBlank;

/**
 * Formularz „Zostań kurierem” (US-KUR-03 KA1, KA2).
 * Te same pola i reguły co rejestracja klienta (dziedziczenie) plus dzielnica, w której kandydat chce jeździć.
 */
public class FormularzZgloszeniaKuriera extends FormularzRejestracji {

    @NotBlank(message = "Wybierz dzielnicę")
    private String strefa;

    public String getStrefa() { return strefa; }
    public void setStrefa(String strefa) { this.strefa = strefa; }
}
