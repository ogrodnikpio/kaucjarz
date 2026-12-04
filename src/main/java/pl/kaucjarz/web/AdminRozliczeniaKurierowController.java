package pl.kaucjarz.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.rozliczenie.DlugKuriera;
import pl.kaucjarz.rozliczenie.Kwoty;
import pl.kaucjarz.rozliczenie.RozliczeniaKurierowService;

/** US-ADM-04 KA3–KA6: ile kurierzy mają oddać firmie i oznaczanie wpłat (symulacja). Tylko rola ADMIN. */
@Controller
public class AdminRozliczeniaKurierowController {

    private final RozliczeniaKurierowService rozliczenia;
    private final Kwoty kwoty;

    public AdminRozliczeniaKurierowController(RozliczeniaKurierowService rozliczenia, Kwoty kwoty) {
        this.rozliczenia = rozliczenia;
        this.kwoty = kwoty;
    }

    @GetMapping("/admin/rozliczenia-kurierow")
    public String lista(Model model) {
        var dlugi = rozliczenia.dlugi();
        model.addAttribute("dlugi", dlugi);
        model.addAttribute("sumaGroszy", dlugi.stream().mapToLong(DlugKuriera::kwotaGroszy).sum());
        return "admin/rozliczenia-kurierow";
    }

    @GetMapping("/admin/rozliczenia-kurierow/{id}")
    public String kurier(@PathVariable Long id, Model model) {
        model.addAttribute("kurier", znajdz(id));
        model.addAttribute("saldoGroszy", rozliczenia.saldoGroszy(id));
        model.addAttribute("historia", rozliczenia.historia(id));
        return "admin/rozliczenia-kuriera";
    }

    @PostMapping("/admin/rozliczenia-kurierow/{id}/wplata")
    public String wplata(@PathVariable Long id, RedirectAttributes flash) {
        Konto k = znajdz(id);
        try {
            long kwota = rozliczenia.oznaczWplate(id);
            flash.addFlashAttribute("komunikat", "Zapisano wpłatę " + kwoty.zl(kwota) + " od kuriera "
                    + k.getImie() + " (symulacja). Kurier nie ma już nic do oddania.");
        } catch (IllegalStateException e) {   // KA6
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/admin/rozliczenia-kurierow/" + id;
    }

    private Konto znajdz(Long id) {
        try {
            return rozliczenia.kurier(id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
