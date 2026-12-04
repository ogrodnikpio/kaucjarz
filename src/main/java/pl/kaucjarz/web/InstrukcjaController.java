package pl.kaucjarz.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Strona „Jak przygotować worek” (US-B2C-07), do której linkuje formularz zamówienia (US-B2C-02 KA1). */
@Controller
public class InstrukcjaController {

    @GetMapping("/jak-przygotowac-worek")
    public String instrukcja() {
        return "jak-przygotowac-worek";
    }
}
