package pl.kaucjarz.web;

import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import pl.kaucjarz.konto.EmailZajetyException;
import pl.kaucjarz.konto.FormularzRejestracji;
import pl.kaucjarz.konto.FormularzRejestracjiFirmy;
import pl.kaucjarz.konto.FormularzZgloszeniaKuriera;
import pl.kaucjarz.strefa.StrefaService;
import pl.kaucjarz.konto.RejestracjaService;

/** Rejestracja klienta (US-B2C-01), zgłoszenie kuriera (US-KUR-03), logowanie i polityka prywatności. */
@Controller
public class AuthController {

    private final RejestracjaService rejestracja;
    private final StrefaService strefy;

    public AuthController(RejestracjaService rejestracja, StrefaService strefy) {
        this.rejestracja = rejestracja;
        this.strefy = strefy;
    }

    @GetMapping("/rejestracja")
    public String formularzRejestracji(Model model) {
        model.addAttribute("formularz", new FormularzRejestracji());
        return "rejestracja";
    }

    @PostMapping("/rejestracja")
    public String zarejestruj(@Valid @ModelAttribute("formularz") FormularzRejestracji formularz,
                              BindingResult bledy,
                              HttpServletRequest request) throws ServletException {
        // KA3: brak zgody i inne błędy walidacji -> wracamy do formularza z zaznaczonymi polami
        if (bledy.hasErrors()) {
            return "rejestracja";
        }
        try {
            rejestracja.zarejestrujKlienta(formularz);
        } catch (EmailZajetyException e) {
            // KA2
            bledy.rejectValue("email", "zajety", "Konto z tym adresem już istnieje");
            return "rejestracja";
        }
        // KA1: od razu logujemy nowego klienta i pokazujemy pulpit
        request.login(RejestracjaService.normalizujEmail(formularz.getEmail()), formularz.getHaslo());
        return "redirect:/klient";
    }

    // ---------- US-B2B-01: rejestracja konta firmowego ----------

    @GetMapping("/rejestracja-firmy")
    public String formularzRejestracjiFirmy(Model model) {
        model.addAttribute("formularz", new FormularzRejestracjiFirmy());
        return "rejestracja-firmy";
    }

    @PostMapping("/rejestracja-firmy")
    public String zarejestrujFirme(@Valid @ModelAttribute("formularz") FormularzRejestracjiFirmy formularz,
                                   BindingResult bledy,
                                   HttpServletRequest request) throws ServletException {
        if (bledy.hasErrors()) {
            return "rejestracja-firmy";
        }
        try {
            rejestracja.zarejestrujFirme(formularz);
        } catch (EmailZajetyException e) {
            bledy.rejectValue("email", "zajety", "Konto z tym adresem już istnieje");
            return "rejestracja-firmy";
        }
        request.login(RejestracjaService.normalizujEmail(formularz.getEmail()), formularz.getHaslo());
        return "redirect:/klient";
    }

    // ---------- US-KUR-03: „Zostań kurierem” ----------

    @GetMapping("/zostan-kurierem")
    public String formularzKuriera(Model model) {
        model.addAttribute("formularz", new FormularzZgloszeniaKuriera());
        model.addAttribute("strefy", strefy.nazwyAktywnychStref());
        return "zostan-kurierem";
    }

    @PostMapping("/zostan-kurierem")
    public String zglosKuriera(@Valid @ModelAttribute("formularz") FormularzZgloszeniaKuriera formularz,
                               BindingResult bledy, Model model) {
        List<String> aktywne = strefy.nazwyAktywnychStref();
        model.addAttribute("strefy", aktywne);
        // KA1, KA2: wszystkie dzielnice tylko z listy aktywnych (ręcznie zmieniony formularz nie przejdzie)
        if (!bledy.hasFieldErrors("strefy") && !aktywne.containsAll(formularz.getStrefy())) {
            bledy.rejectValue("strefy", "lista", "Wybierz dzielnice z listy");
        }
        if (bledy.hasErrors()) {
            return "zostan-kurierem";   // KA2
        }
        try {
            rejestracja.zglosKuriera(formularz);
        } catch (EmailZajetyException e) {
            bledy.rejectValue("email", "zajety", "Konto z tym adresem już istnieje");   // KA2
            return "zostan-kurierem";
        }
        model.addAttribute("imie", formularz.getImie());
        return "zostan-kurierem-wyslano";
    }

    @GetMapping("/logowanie")
    public String logowanie() {
        return "logowanie";
    }

    @GetMapping("/polityka-prywatnosci")
    public String politykaPrywatnosci() {
        return "polityka-prywatnosci";
    }
}
