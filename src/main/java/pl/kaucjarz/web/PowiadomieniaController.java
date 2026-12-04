package pl.kaucjarz.web;

import java.security.Principal;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import pl.kaucjarz.powiadomienie.PowiadomienieService;

/**
 * Ekran powiadomień zalogowanego użytkownika (/powiadomienia).
 * Dostępny dla każdego zalogowanego (klient, kurier, admin).
 */
@Controller
public class PowiadomieniaController {

    private final PowiadomienieService powiadomienia;

    public PowiadomieniaController(PowiadomienieService powiadomienia) {
        this.powiadomienia = powiadomienia;
    }

    @GetMapping("/powiadomienia")
    public String lista(Principal principal, Model model) {
        model.addAttribute("powiadomienia", powiadomienia.listaDla(principal.getName()));
        return "powiadomienia";
    }

    @PostMapping("/powiadomienia/{id}/przeczytaj")
    public String przeczytaj(@PathVariable Long id, Principal principal) {
        Optional<String> link = powiadomienia.oznaczPrzeczytane(id, principal.getName());
        if (link.isPresent() && link.get().startsWith("/")) {
            return "redirect:" + link.get();
        }
        return "redirect:/powiadomienia";
    }

    @PostMapping("/powiadomienia/przeczytaj-wszystkie")
    public String przeczytajWszystkie(Principal principal) {
        powiadomienia.oznaczWszystkiePrzeczytane(principal.getName());
        return "redirect:/powiadomienia";
    }
}
