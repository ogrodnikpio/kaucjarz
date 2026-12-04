package pl.kaucjarz.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.rozliczenie.Cennik;
import pl.kaucjarz.rozliczenie.CennikService;
import pl.kaucjarz.rozliczenie.Kwoty;
import pl.kaucjarz.rozliczenie.ModelProwizji;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.strefa.StrefyAdminService;

/** US-ADM-03: ekrany „Cennik” i „Strefy” w panelu admina. */
@Controller
public class AdminKonfiguracjaController {

    private final CennikService cennik;
    private final StrefyAdminService strefy;
    private final Kwoty kwoty;

    public AdminKonfiguracjaController(CennikService cennik, StrefyAdminService strefy, Kwoty kwoty) {
        this.cennik = cennik;
        this.strefy = strefy;
        this.kwoty = kwoty;
    }

    // ---------- Cennik (KA1, KA2, KA6) ----------

    @GetMapping("/admin/cennik")
    public String cennik(Model model) {
        Cennik c = cennik.aktualny();
        model.addAttribute("cennik", c);
        model.addAttribute("modele", ModelProwizji.values());
        model.addAttribute("ostrzezenie", CennikService.ostrzezenie(c.getModel(), c.getStawka()));
        // US-ADM-04 KA1, KA2: stawka kuriera w punkcie zwrotu
        int stawkaKuriera = cennik.stawkaKuriera();
        model.addAttribute("stawkaKuriera", stawkaKuriera);
        model.addAttribute("ostrzezenieKuriera", CennikService.ostrzezenieKuriera(c, stawkaKuriera));
        if (!model.containsAttribute("wartoscKuriera")) {
            model.addAttribute("wartoscKuriera", kwoty.zl(stawkaKuriera).replace(" zł", ""));
        }
        if (!model.containsAttribute("wybranyModel")) {
            model.addAttribute("wybranyModel", c.getModel());
            // wartość w polu: "0,10" dla stałej opłaty, "15" dla procentu
            model.addAttribute("wartosc", c.getModel() == ModelProwizji.STALA_ZA_SZTUKE
                    ? kwoty.zl(c.getStawka()).replace(" zł", "") : String.valueOf(c.getStawka()));
        }
        return "admin/cennik";
    }

    @PostMapping("/admin/cennik")
    public String zapiszCennik(@RequestParam(required = false) ModelProwizji model,
                               @RequestParam(required = false) String wartosc, RedirectAttributes flash) {
        try {
            Cennik c = cennik.zmien(model, wartosc);
            flash.addFlashAttribute("komunikat", "Zapisano. Nowa stawka " + kwoty.stawka(c.getModel(), c.getStawka())
                    + " obowiązuje dla rozliczeń zatwierdzanych od teraz.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            flash.addFlashAttribute("wybranyModel", model);
            flash.addFlashAttribute("wartosc", wartosc);
        }
        return "redirect:/admin/cennik";
    }

    /** US-ADM-04 KA1: nowa stawka kuriera za sztukę w punkcie zwrotu. */
    @PostMapping("/admin/cennik/kurier")
    public String zapiszStawkeKuriera(@RequestParam(required = false) String wartoscKuriera, RedirectAttributes flash) {
        try {
            var s = cennik.zmienStawkeKuriera(wartoscKuriera);
            flash.addFlashAttribute("komunikat", "Zapisano. Stawka kuriera " + kwoty.zl(s.getGroszyZaSztuke())
                    + "/szt. obowiązuje dla paragonów rozliczanych od teraz.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            flash.addFlashAttribute("wartoscKuriera", wartoscKuriera);
        }
        return "redirect:/admin/cennik";
    }

    // ---------- Strefy (KA3, KA4, KA5) ----------

    @GetMapping("/admin/strefy")
    public String strefy(Model model) {
        model.addAttribute("strefy", strefy.wszystkie());
        return "admin/strefy";
    }

    @PostMapping("/admin/strefy")
    public String dodajStrefe(@RequestParam(required = false) String nazwa,
                              @RequestParam(required = false) String kody, RedirectAttributes flash) {
        try {
            Strefa s = strefy.dodaj(nazwa, kody);
            flash.addFlashAttribute("komunikat", "Dodano strefę „" + s.getNazwa() + "”, liczba kodów: " + s.getKody().size() + ".");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            flash.addFlashAttribute("nazwa", nazwa);
            flash.addFlashAttribute("kody", kody);
        }
        return "redirect:/admin/strefy";
    }

    @PostMapping("/admin/strefy/{id}/wylacz")
    public String wylacz(@PathVariable Long id, RedirectAttributes flash) {
        try {
            Strefa s = strefy.wylacz(id);
            flash.addFlashAttribute("komunikat", "Wyłączono strefę „" + s.getNazwa()
                    + "”. Nowe zamówienia na jej kody są blokowane, złożone zlecenia realizują się normalnie.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/admin/strefy";
    }

    @PostMapping("/admin/strefy/{id}/wlacz")
    public String wlacz(@PathVariable Long id, RedirectAttributes flash) {
        try {
            Strefa s = strefy.wlacz(id);
            flash.addFlashAttribute("komunikat", "Włączono strefę „" + s.getNazwa() + "”.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/admin/strefy";
    }
}
