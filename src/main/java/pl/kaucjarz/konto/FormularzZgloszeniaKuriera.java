package pl.kaucjarz.konto;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;

/**
 * Formularz „Zostań kurierem” (US-KUR-03 KA1, KA2).
 * Te same pola i reguły co rejestracja klienta (dziedziczenie) plus jedna lub kilka dzielnic,
 * w których kandydat chce jeździć (pola wyboru, każde zaznaczone pole to jedna wartość na liście).
 */
public class FormularzZgloszeniaKuriera extends FormularzRejestracji {

    @NotEmpty(message = "Wybierz co najmniej jedną dzielnicę")
    private List<String> strefy = new ArrayList<>();

    public List<String> getStrefy() { return strefy; }
    public void setStrefy(List<String> strefy) { this.strefy = strefy == null ? new ArrayList<>() : strefy; }
}
