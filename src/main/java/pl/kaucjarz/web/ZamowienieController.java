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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.zlecenie.FormularzZamowienia;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.ZamowienieService;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Formularz „Zamów odbiór” i ekran potwierdzenia (US-B2C-02), zapamiętany adres (US-B2C-10). Adresy /klient/** są tylko dla roli KLIENT. */
@Controller
public class ZamowienieController {

    private final ZamowienieService zamowienia;
    private final ZlecenieRepository zlecenia;
    private final WorekRepository worki;
    private final KontoRepository konta;

    public ZamowienieController(ZamowienieService zamowienia, ZlecenieRepository zlecenia, WorekRepository worki,
                                KontoRepository konta) {
        this.konta = konta;
        this.worki = worki;
        this.zamowienia = zamowienia;
        this.zlecenia = zlecenia;
    }

    /** KA1. Parametr kod przychodzi z przycisku „Zamów odbiór” po sprawdzeniu strefy (US-B2C-03 KA1). */
    @GetMapping("/klient/zamowienie")
    public String formularz(@RequestParam(required = false) String kod, Principal principal, Model model) {
        FormularzZamowienia f = zamowienia.nowyFormularz(principal.getName(), kod);   // US-B2C-10 KA2, KA7
        model.addAttribute("formularz", f);
        zamowienia.ostrzezenieOStrefie(f).ifPresent(o -> model.addAttribute("ostrzezenieStrefy", o)); // US-B2C-10 KA5
        dodajListy(model, principal);
        return "klient/zamowienie";
    }

    /** US-B2C-10 KA6: klient usuwa zapisany adres i wraca do pustego formularza. */
    @PostMapping("/klient/adres/usun")
    public String usunAdres(Principal principal, RedirectAttributes komunikaty) {
        zamowienia.usunZapisanyAdres(principal.getName());
        komunikaty.addFlashAttribute("adresUsuniety", true);
        return "redirect:/klient/zamowienie";
    }

    @PostMapping("/klient/zamowienie")
    public String zamow(@Valid @ModelAttribute("formularz") FormularzZamowienia f, BindingResult bledy,
                        Principal principal, Model model) {
        Optional<Zlecenie> zapisane = zamowienia.zamow(f, principal.getName(), bledy);
        if (zapisane.isEmpty()) {
            dodajListy(model, principal);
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

    private void dodajListy(Model model, Principal principal) {
        model.addAttribute("dni", zamowienia.dostepneDni());      // KA3
        model.addAttribute("okna", OknoOdbioru.values());
        // US-B2C-10: przycisk „Usuń zapisany adres” tylko, gdy jest co usuwać
        model.addAttribute("zapisanyAdres", konta.findByEmail(principal.getName())
                .filter(Konto::maZapisanyAdres).orElse(null));
    }
}
