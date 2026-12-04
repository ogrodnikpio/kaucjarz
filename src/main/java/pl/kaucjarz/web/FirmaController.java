package pl.kaucjarz.web;

import java.security.Principal;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.konto.FormularzDanychFirmy;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.RejestracjaService;

/**
 * Ekran „Dane firmy i faktury” w panelu klienta (US-B2B-01).
 * Firma może tu podejrzeć i zaktualizować nazwę, NIP oraz adres do faktury;
 * zwykły klient może dodać dane firmy i przejść na konto firmowe.
 */
@Controller
public class FirmaController {

    private final KontoRepository konta;
    private final RejestracjaService rejestracja;

    public FirmaController(KontoRepository konta, RejestracjaService rejestracja) {
        this.konta = konta;
        this.rejestracja = rejestracja;
    }

    @GetMapping("/klient/firma")
    public String formularz(Principal principal, Model model) {
        Konto konto = konta.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("konto", konto);
        model.addAttribute("formularz", FormularzDanychFirmy.zKonta(konto));
        return "klient/firma";
    }

    @PostMapping("/klient/firma")
    public String zapisz(@Valid @ModelAttribute("formularz") FormularzDanychFirmy formularz,
                         BindingResult bledy,
                         Principal principal,
                         Model model,
                         RedirectAttributes flash) {
        Konto konto = konta.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("konto", konto);
        if (bledy.hasErrors()) {
            return "klient/firma";
        }
        rejestracja.zapiszDaneFirmy(principal.getName(), formularz);
        flash.addFlashAttribute("komunikat", "Dane firmy do faktury zostały zapisane.");
        return "redirect:/klient/firma";
    }
}
