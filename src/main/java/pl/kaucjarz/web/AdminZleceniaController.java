package pl.kaucjarz.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.PrzypisywanieService;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.ZamowienieService;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** „Zlecenia do przypisania” dla admina (US-ADM-01). Adresy /admin/** są tylko dla roli ADMIN. */
@Controller
public class AdminZleceniaController {

    private final ZlecenieRepository zlecenia;
    private final KontoRepository konta;
    private final PrzypisywanieService przypisywanie;
    private final ZamowienieService zamowienia;

    public AdminZleceniaController(ZlecenieRepository zlecenia, KontoRepository konta,
                                   PrzypisywanieService przypisywanie, ZamowienieService zamowienia) {
        this.zlecenia = zlecenia;
        this.konta = konta;
        this.przypisywanie = przypisywanie;
        this.zamowienia = zamowienia;
    }

    /** KA1: ZAMOWIONE i NIEODEBRANE z filtrem po dniu; niżej PRZYPISANE, żeby dało się zmienić kuriera (KA3). */
    @GetMapping("/admin/zlecenia")
    public String lista(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dzien,
                        Model model) {
        model.addAttribute("dzien", dzien);
        model.addAttribute("doPrzypisania",
                zlecenia.dlaAdmina(List.of(StatusZlecenia.ZAMOWIONE, StatusZlecenia.NIEODEBRANE), dzien));
        model.addAttribute("przypisane", zlecenia.dlaAdmina(List.of(StatusZlecenia.PRZYPISANE), dzien));
        model.addAttribute("kurierzy", konta.aktywneWRoli(Rola.KURIER));
        model.addAttribute("dni", zamowienia.dostepneDni());      // do nowego terminu (KA4)
        model.addAttribute("okna", OknoOdbioru.values());
        return "admin/zlecenia";
    }

    /** KA2–KA5. Po zapisie wracamy na listę z tym samym filtrem dnia. */
    @PostMapping("/admin/zlecenia/{id}/przypisz")
    public String przypisz(@PathVariable Long id,
                           @RequestParam(required = false) Long kurierId,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nowaData,
                           @RequestParam(required = false) OknoOdbioru noweOkno,
                           @RequestParam(required = false) String dzien,
                           RedirectAttributes flash) {
        try {
            Zlecenie z = przypisywanie.przypisz(id, kurierId, nowaData, noweOkno);
            flash.addFlashAttribute("komunikat",
                    z.getNumer() + ": przypisano do " + z.getKurier().getImie() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("blad", "Zlecenie nr " + id + ": " + e.getMessage());
        }
        return "redirect:/admin/zlecenia" + (dzien == null || dzien.isBlank() ? "" : "?dzien=" + dzien);
    }
}
