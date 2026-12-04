package pl.kaucjarz.web;

import java.security.Principal;
import java.util.Optional;

import jakarta.validation.Valid;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import pl.kaucjarz.strefa.StrefaService;
import pl.kaucjarz.zlecenie.FormularzZamowienia;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.ZamowienieService;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Formularz „Zamów odbiór” i ekran potwierdzenia (US-B2C-02). Adresy /klient/** są tylko dla roli KLIENT. */
@Controller
public class ZamowienieController {

    private final ZamowienieService zamowienia;
    private final ZlecenieRepository zlecenia;
    private final WorekRepository worki;

    public ZamowienieController(ZamowienieService zamowienia, ZlecenieRepository zlecenia, WorekRepository worki) {
        this.worki = worki;
        this.zamowienia = zamowienia;
        this.zlecenia = zlecenia;
    }

    /** KA1. Parametr kod przychodzi z przycisku „Zamów odbiór” po sprawdzeniu strefy (US-B2C-03 KA1). */
    @GetMapping("/klient/zamowienie")
    public String formularz(@RequestParam(required = false) String kod, Model model) {
        FormularzZamowienia f = new FormularzZamowienia();
        if (StrefaService.poprawnyFormat(kod)) {
            f.setKodPocztowy(kod);
        }
        model.addAttribute("formularz", f);
        dodajListy(model);
        return "klient/zamowienie";
    }

    @PostMapping("/klient/zamowienie")
    public String zamow(@Valid @ModelAttribute("formularz") FormularzZamowienia f, BindingResult bledy,
                        Principal principal, Model model) {
        Optional<Zlecenie> zapisane = zamowienia.zamow(f, principal.getName(), bledy);
        if (zapisane.isEmpty()) {
            dodajListy(model);
            return "klient/zamowienie";      // KA4, KA5, KA6: formularz z błędami, zlecenie nie powstaje
        }
        // Post/Redirect/Get: odświeżenie strony potwierdzenia nie złoży zamówienia drugi raz
        return "redirect:/klient/zlecenia/" + zapisane.get().getId() + "/potwierdzenie";
    }

    /** KA2: ekran potwierdzenia z numerem, datą, oknem i kodami worków. */
    @GetMapping("/klient/zlecenia/{id}/potwierdzenie")
    public String potwierdzenie(@PathVariable Long id, Principal principal, Model model) {
        Zlecenie z = zlecenia.findByIdAndKlientEmail(id, principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Nie Twoje zlecenie"));
        model.addAttribute("zlecenie", z);
        model.addAttribute("worki", worki.findByZlecenieIdOrderByKod(z.getId()));   // Z-6: kody do wypisania
        return "klient/potwierdzenie";
    }

    private void dodajListy(Model model) {
        model.addAttribute("dni", zamowienia.dostepneDni());      // KA3
        model.addAttribute("okna", OknoOdbioru.values());
    }
}
