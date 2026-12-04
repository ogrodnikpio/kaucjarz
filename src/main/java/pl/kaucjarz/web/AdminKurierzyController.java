package pl.kaucjarz.web;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.konto.StatusKonta;
import pl.kaucjarz.powiadomienie.PowiadomienieService;

/** US-KUR-03 KA4, KA5: admin akceptuje albo odrzuca zgłoszenia kurierów. */
@Controller
public class AdminKurierzyController {

    private final KontoRepository konta;
    private final PowiadomienieService powiadomienia;

    public AdminKurierzyController(KontoRepository konta, PowiadomienieService powiadomienia) {
        this.konta = konta;
        this.powiadomienia = powiadomienia;
    }

    @GetMapping("/admin/kurierzy")
    public String lista(Model model) {
        model.addAttribute("zgloszenia", konta.findByRolaAndStatusOrderByUtworzonoAt(Rola.KURIER, StatusKonta.OCZEKUJE));
        model.addAttribute("aktywni", konta.aktywneWRoli(Rola.KURIER));
        return "admin/kurierzy";
    }

    @PostMapping("/admin/kurierzy/{id}/akceptuj")
    @Transactional
    public String akceptuj(@PathVariable Long id, RedirectAttributes flash) {
        return zmien(id, true, flash);
    }

    @PostMapping("/admin/kurierzy/{id}/odrzuc")
    @Transactional
    public String odrzuc(@PathVariable Long id, RedirectAttributes flash) {
        return zmien(id, false, flash);
    }

    private String zmien(Long id, boolean akceptuj, RedirectAttributes flash) {
        Konto k = konta.findById(id).filter(x -> x.getRola() == Rola.KURIER).orElse(null);
        if (k == null) {
            flash.addFlashAttribute("blad", "Nie ma takiego zgłoszenia.");
            return "redirect:/admin/kurierzy";
        }
        try {
            if (akceptuj) {
                k.akceptuj();
                powiadomienia.wyslij(k.getEmail(),
                        "Twoje konto kuriera zostało zaakceptowane! Możesz już brać kursy.",
                        "/kurier/wolne");
                flash.addFlashAttribute("komunikat", k.getImie() + " może się już logować i dostawać kursy.");
            } else {
                k.odrzuc();
                flash.addFlashAttribute("komunikat", "Odrzucono zgłoszenie: " + k.getImie() + ".");
            }
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/admin/kurierzy";
    }
}
