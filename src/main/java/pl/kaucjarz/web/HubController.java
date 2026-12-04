package pl.kaucjarz.web;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.rozliczenie.FormularzPrzeliczenia;
import pl.kaucjarz.rozliczenie.PrzeliczenieService;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Worek;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Hub: przeliczanie worków i zatwierdzanie rozliczeń (US-ADM-02).
 * W MVP operator huba to rola ADMIN, więc adresy są pod /admin/** (tylko ADMIN).
 */
@Controller
public class HubController {

    private final PrzeliczenieService przeliczenie;
    private final WorekRepository worki;
    private final ZlecenieRepository zlecenia;

    public HubController(PrzeliczenieService przeliczenie, WorekRepository worki, ZlecenieRepository zlecenia) {
        this.przeliczenie = przeliczenie;
        this.worki = worki;
        this.zlecenia = zlecenia;
    }

    /** Start huba: szukanie worka po kodzie (KA1) i lista zleceń czekających na przeliczenie lub zatwierdzenie. */
    @GetMapping("/admin/hub")
    public String hub(@RequestParam(required = false) String kod, Model model) {
        if (kod != null && !kod.isBlank()) {
            String k = kod.trim().toUpperCase();
            var w = worki.findByKod(k);
            if (w.isPresent() && w.get().isOdebrany() && !w.get().getZlecenie().isDoPunktuZwrotu()) {
                return "redirect:/admin/hub/worki/" + k;
            }
            String blad;
            if (w.isEmpty()) {
                blad = "Nie ma worka o kodzie " + k;
            } else if (!w.get().isOdebrany()) {
                blad = "Worek " + k + " nie został odebrany przez kuriera (" + w.get().getStan() + ").";
            } else {   // US-KUR-04 KA2: tego worka nie ma w hubie
                blad = "Worek " + k + " rozlicza kurier w punkcie zwrotu (zlecenie "
                        + w.get().getZlecenie().getNumer() + "), nie trafia do huba.";
            }
            model.addAttribute("blad", blad);
            model.addAttribute("kod", k);
        }
        // US-KUR-04 KA2: zlecenia wiezione do punktu zwrotu rozlicza kurier, więc ich tu nie ma
        List<Zlecenie> lista = zlecenia.dlaAdmina(List.of(StatusZlecenia.ODEBRANE, StatusZlecenia.PRZELICZONE), null)
                .stream().filter(z -> !z.isDoPunktuZwrotu()).toList();
        model.addAttribute("doPrzeliczenia", lista);
        // KA1 + Z-6: odebrane worki każdego zlecenia, żeby operator wybrał worek z listy
        model.addAttribute("workiZlecen", worki.findByZlecenieIdInAndOdebranyTrueOrderByKod(
                        lista.stream().map(Zlecenie::getId).toList())
                .stream().collect(Collectors.groupingBy(w -> w.getZlecenie().getId())));
        return "admin/hub";
    }

    /** KA1, KA2: worek, jego zlecenie, klient i notatki kuriera oraz formularz wyniku. */
    @GetMapping("/admin/hub/worki/{kod}")
    public String worek(@PathVariable String kod, Model model) {
        Worek w = znajdzWorek(kod);
        FormularzPrzeliczenia f = new FormularzPrzeliczenia();
        if (w.isPrzeliczony()) {   // poprawka (KA5): formularz z poprzednim wynikiem
            f.setPet(w.getPrzyjetePet());
            f.setPuszki(w.getPrzyjetePuszki());
            f.setSzklo(w.getPrzyjeteSzklo());
            f.setBezZnaku(w.getOdrzuconeBezZnaku());
            f.setZgniecione(w.getOdrzuconeZgniecione());
            f.setNieczytelnyKod(w.getOdrzuconeNieczytelnyKod());
        }
        return pokazWorek(w, f, model);
    }

    @PostMapping("/admin/hub/worki/{kod}")
    public String zapiszWorek(@PathVariable String kod, @Valid @ModelAttribute("formularz") FormularzPrzeliczenia f,
                              BindingResult bledy, Model model, RedirectAttributes flash) {
        Worek w = znajdzWorek(kod);
        if (bledy.hasErrors()) {
            return pokazWorek(w, f, model);
        }
        try {
            przeliczenie.zapiszWynik(w.getKod(), f);
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());   // KA5: po rozliczeniu edycja zablokowana
            return "redirect:/admin/hub/worki/" + w.getKod();
        }
        flash.addFlashAttribute("komunikat", "Zapisano wynik worka " + w.getKod() + ".");
        return "redirect:/admin/hub/zlecenia/" + w.getZlecenie().getId();
    }

    /** KA3–KA5: worki zlecenia, podsumowanie i przycisk „Zatwierdź rozliczenie”. */
    @GetMapping("/admin/hub/zlecenia/{id}")
    public String zlecenie(@PathVariable Long id, Model model) {
        Zlecenie z = zlecenia.findWithKlientById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("zlecenie", z);
        model.addAttribute("worki", worki.findByZlecenieIdAndOdebranyTrueOrderByKod(id));   // tylko zabrane przez kuriera
        model.addAttribute("cennik", przeliczenie.aktualnyCennik());
        model.addAttribute("podsumowanie", przeliczenie.podsumowanie(id));
        model.addAttribute("rozliczenie", przeliczenie.rozliczenie(id).orElse(null));
        model.addAttribute("moznaPrzeliczac", PrzeliczenieService.moznaPrzeliczac(z));
        return "admin/hub-zlecenie";
    }

    @PostMapping("/admin/hub/zlecenia/{id}/zatwierdz")
    public String zatwierdz(@PathVariable Long id, RedirectAttributes flash) {
        try {
            przeliczenie.zatwierdz(id);
            flash.addFlashAttribute("komunikat", "Rozliczenie zatwierdzone. Kwota netto trafiła na saldo klienta.");
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/admin/hub/zlecenia/" + id;
    }

    private Worek znajdzWorek(String kod) {
        return worki.findByKod(kod.trim().toUpperCase())
                .filter(Worek::isOdebrany)   // worek nieodebrany albo jeszcze u klienta: w hubie go nie ma
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String pokazWorek(Worek w, FormularzPrzeliczenia f, Model model) {
        model.addAttribute("worek", w);
        model.addAttribute("zlecenie", w.getZlecenie());
        model.addAttribute("formularz", f);
        model.addAttribute("moznaPrzeliczac", PrzeliczenieService.moznaPrzeliczac(w.getZlecenie()));
        return "admin/hub-worek";
    }
}
