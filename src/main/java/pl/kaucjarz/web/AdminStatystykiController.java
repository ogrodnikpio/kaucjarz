package pl.kaucjarz.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import pl.kaucjarz.rozliczenie.StatystykiService;

/**
 * Dashboard statystyk dla admina (/admin/statystyki).
 * Dostęp tylko dla roli ADMIN (SecurityConfig: /admin/**).
 */
@Controller
public class AdminStatystykiController {

    private final StatystykiService statystyki;

    public AdminStatystykiController(StatystykiService statystyki) {
        this.statystyki = statystyki;
    }

    @GetMapping("/admin/statystyki")
    public String statystyki(Model model) {
        model.addAttribute("s", statystyki.podsumowanie());
        return "admin/statystyki";
    }
}
