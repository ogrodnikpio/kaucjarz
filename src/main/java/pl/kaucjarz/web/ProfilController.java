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

import pl.kaucjarz.konto.FormularzProfilu;
import pl.kaucjarz.konto.FormularzZmianyHasla;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.ProfilService;

/**
 * Ekran profilu zalogowanego użytkownika (/profil): edycja imienia oraz zmiana hasła.
 * Dostępny dla każdej zalogowanej roli (klient, kurier, admin).
 */
@Controller
public class ProfilController {

    private final KontoRepository konta;
    private final ProfilService profil;

    public ProfilController(KontoRepository konta, ProfilService profil) {
        this.konta = konta;
        this.profil = profil;
    }

    @GetMapping("/profil")
    public String profil(Principal principal, Model model) {
        Konto konto = konta.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("konto", konto);
        model.addAttribute("formularzProfilu", FormularzProfilu.zKonta(konto));
        model.addAttribute("formularzHasla", new FormularzZmianyHasla());
        return "profil";
    }

    @PostMapping("/profil/dane")
    public String zapiszDane(@Valid @ModelAttribute("formularzProfilu") FormularzProfilu formularz,
                             BindingResult bledy,
                             Principal principal,
                             Model model,
                             RedirectAttributes flash) {
        Konto konto = konta.findByEmail(principal.getName()).orElseThrow();
        if (bledy.hasErrors()) {
            model.addAttribute("konto", konto);
            model.addAttribute("formularzHasla", new FormularzZmianyHasla());
            return "profil";
        }
        profil.zmienImie(principal.getName(), formularz.getImie());
        flash.addFlashAttribute("komunikat", "Imię zostało zaktualizowane.");
        return "redirect:/profil";
    }

    @PostMapping("/profil/haslo")
    public String zmienHaslo(@Valid @ModelAttribute("formularzHasla") FormularzZmianyHasla formularz,
                             BindingResult bledy,
                             Principal principal,
                             Model model,
                             RedirectAttributes flash) {
        Konto konto = konta.findByEmail(principal.getName()).orElseThrow();
        if (bledy.hasErrors()) {
            model.addAttribute("konto", konto);
            model.addAttribute("formularzProfilu", FormularzProfilu.zKonta(konto));
            return "profil";
        }
        try {
            profil.zmienHaslo(principal.getName(), formularz.getObecneHaslo(), formularz.getNoweHaslo());
        } catch (IllegalArgumentException e) {
            bledy.rejectValue("obecneHaslo", "zle", e.getMessage());
            model.addAttribute("konto", konto);
            model.addAttribute("formularzProfilu", FormularzProfilu.zKonta(konto));
            return "profil";
        }
        flash.addFlashAttribute("komunikat", "Hasło zostało zmienione.");
        return "redirect:/profil";
    }
}
