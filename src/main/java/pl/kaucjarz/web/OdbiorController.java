package pl.kaucjarz.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.zlecenie.FormularzOdbioru;
import pl.kaucjarz.zlecenie.OdbiorService;
import pl.kaucjarz.zlecenie.PowodNieodebrania;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Zlecenie;

/** Ekran kursu dla kuriera: „Potwierdź odbiór” i „Nie udało się odebrać” (US-KUR-02). Tylko rola KURIER. */
@Controller
public class OdbiorController {

    private final OdbiorService odbior;

    public OdbiorController(OdbiorService odbior) {
        this.odbior = odbior;
    }

    @GetMapping("/kurier/zlecenia/{id}")
    public String kurs(@PathVariable Long id, Principal principal, Model model) {
        Zlecenie z = odbior.zlecenieKuriera(id, principal.getName());   // KA6
        // KA1: wiersz na każdy worek zlecenia, nic niezaznaczone (kurier zaznacza to, co faktycznie zabiera)
        return pokaz(z, FormularzOdbioru.dla(odbior.workiZlecenia(id)), model);
    }

    @PostMapping("/kurier/zlecenia/{id}/odbior")
    public String potwierdz(@PathVariable Long id, @ModelAttribute("formularz") FormularzOdbioru f,
                            BindingResult bledy, Principal principal, Model model, RedirectAttributes flash) {
        if (!odbior.potwierdzOdbior(id, principal.getName(), f, bledy)) {
            return pokaz(odbior.zlecenieKuriera(id, principal.getName()), f, model);
        }
        flash.addFlashAttribute("komunikat", "Odbiór potwierdzony.");
        return "redirect:/kurier";
    }

    @PostMapping("/kurier/zlecenia/{id}/nieodebrane")
    public String nieodebrane(@PathVariable Long id, @RequestParam(required = false) PowodNieodebrania powod,
                              Principal principal, RedirectAttributes flash) {
        try {
            odbior.nieodebrane(id, principal.getName(), powod);
            flash.addFlashAttribute("komunikat", "Zapisano nieudany odbiór. Zlecenie wraca do admina.");
            return "redirect:/kurier";
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            return "redirect:/kurier/zlecenia/" + id;
        }
    }

    private String pokaz(Zlecenie z, FormularzOdbioru f, Model model) {
        model.addAttribute("zlecenie", z);
        model.addAttribute("formularz", f);
        model.addAttribute("czekaNaOdbior", z.getStatus() == StatusZlecenia.PRZYPISANE);
        model.addAttribute("powody", PowodNieodebrania.values());
        return "kurier/kurs";
    }
}
