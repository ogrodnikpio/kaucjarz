package pl.kaucjarz.web;

import java.security.Principal;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.rozliczenie.FormularzParagonu;
import pl.kaucjarz.rozliczenie.Kwoty;
import pl.kaucjarz.rozliczenie.PunktZwrotuService;
import pl.kaucjarz.rozliczenie.Rozliczenie;
import pl.kaucjarz.rozliczenie.RozliczeniaKurierowService;
import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * Kurier rozlicza paragon z punktu zwrotu (US-KUR-04 KA4, KA5, KA7) i ogląda, ile ma oddać firmie (KA6).
 * Adresy pod /kurier/**, więc tylko rola KURIER.
 */
@Controller
public class PunktZwrotuController {

    private final PunktZwrotuService punkt;
    private final RozliczeniaKurierowService rozliczenia;
    private final Kwoty kwoty;

    public PunktZwrotuController(PunktZwrotuService punkt, RozliczeniaKurierowService rozliczenia, Kwoty kwoty) {
        this.punkt = punkt;
        this.rozliczenia = rozliczenia;
        this.kwoty = kwoty;
    }

    @GetMapping("/kurier/zlecenia/{id}/paragon")
    public String formularz(@PathVariable Long id, Principal principal, Model model, RedirectAttributes flash) {
        Zlecenie z = punkt.zlecenieKuriera(id, principal.getName());   // KA7: cudze -> 403
        if (!z.czekaNaParagon()) {
            flash.addFlashAttribute("blad", "Zlecenie " + z.getNumer() + " nie czeka na rozliczenie w punkcie zwrotu.");
            return "redirect:/kurier";
        }
        return pokaz(z, new FormularzParagonu(), model);
    }

    /** multipart/form-data: liczby sztuk jako pola formularza, zdjęcie jako plik „zdjecie”. */
    @PostMapping("/kurier/zlecenia/{id}/paragon")
    public String rozlicz(@PathVariable Long id, @Valid @ModelAttribute("formularz") FormularzParagonu f,
                          BindingResult bledy, @RequestParam(required = false) MultipartFile zdjecie,
                          Principal principal, Model model, RedirectAttributes flash) {
        Rozliczenie r = punkt.rozlicz(id, principal.getName(), f, zdjecie, bledy);
        if (r == null) {
            return pokaz(punkt.zlecenieKuriera(id, principal.getName()), f, model);
        }
        flash.addFlashAttribute("komunikat", "Rozliczono " + r.getZlecenie().getNumer()
                + ": kaucja " + kwoty.zl(r.getBruttoGroszy())
                + ", Twój udział " + kwoty.zl(r.getUdzialKurieraGroszy())
                + ", do oddania firmie " + kwoty.zl(r.getDoOddaniaGroszy())
                + ". Klient dostał " + kwoty.zl(r.getNettoGroszy()) + " na saldo.");
        return "redirect:/kurier/rozliczenie";
    }

    /** KA6: ile mam oddać firmie, historia, i co jeszcze czeka na paragon (KA3). */
    @GetMapping("/kurier/rozliczenie")
    public String saldo(Principal principal, Model model) {
        model.addAttribute("saldoGroszy", rozliczenia.saldoGroszy(principal.getName()));
        model.addAttribute("historia", rozliczenia.historia(principal.getName()));
        model.addAttribute("doRozliczenia", punkt.doRozliczenia(principal.getName()));
        return "kurier/rozliczenie";
    }

    private String pokaz(Zlecenie z, FormularzParagonu f, Model model) {
        model.addAttribute("zlecenie", z);
        model.addAttribute("formularz", f);
        model.addAttribute("stawkaKuriera", punkt.stawkaKuriera());
        return "kurier/paragon";
    }
}
