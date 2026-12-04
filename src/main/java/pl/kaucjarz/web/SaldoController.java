package pl.kaucjarz.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.rozliczenie.Fundacja;
import pl.kaucjarz.rozliczenie.FundacjaRepository;
import pl.kaucjarz.rozliczenie.Kwoty;
import pl.kaucjarz.rozliczenie.SaldoService;
import pl.kaucjarz.rozliczenie.WyplataService;

/**
 * „Co zrobić z saldem”: wypłata (symulacja) albo darowizna (US-B2C-06).
 * Każda operacja ma dwa kroki: formularz -> strona „Potwierdź” -> zapis. Bez JavaScriptu.
 */
@Controller
public class SaldoController {

    private final SaldoService saldo;
    private final WyplataService wyplaty;
    private final FundacjaRepository fundacje;
    private final Kwoty kwoty;

    public SaldoController(SaldoService saldo, WyplataService wyplaty, FundacjaRepository fundacje, Kwoty kwoty) {
        this.saldo = saldo;
        this.wyplaty = wyplaty;
        this.fundacje = fundacje;
        this.kwoty = kwoty;
    }

    @GetMapping("/klient/saldo")
    public String strona(Principal principal, Model model) {
        long s = saldo.saldoGroszy(principal.getName());
        model.addAttribute("saldoGroszy", s);
        model.addAttribute("moznaWyplacic", s >= WyplataService.MINIMUM_WYPLATY_GROSZY);   // KA2
        model.addAttribute("moznaPrzekazac", s > 0);                                         // KA3
        model.addAttribute("minimum", WyplataService.MINIMUM_WYPLATY_GROSZY);
        model.addAttribute("fundacje", fundacje.findAllByOrderByNazwa());
        return "klient/saldo";
    }

    // ---------- Wypłata (KA1) ----------

    @PostMapping("/klient/saldo/wyplata")
    public String wyplataKrok1(@RequestParam(required = false) String rachunek, Principal principal,
                               Model model, RedirectAttributes flash) {
        var nr = WyplataService.oczyscRachunek(rachunek);
        if (nr.isEmpty()) {
            flash.addFlashAttribute("bladRachunku", "Numer rachunku musi mieć 26 cyfr (spacje są dozwolone).");
            flash.addFlashAttribute("rachunek", rachunek);
            return "redirect:/klient/saldo";
        }
        model.addAttribute("rodzaj", "WYPLATA");
        model.addAttribute("rachunek", nr.get());
        model.addAttribute("odbiorca", "rachunek •••• " + nr.get().substring(22));
        model.addAttribute("saldoGroszy", saldo.saldoGroszy(principal.getName()));
        return "klient/potwierdz-saldo";
    }

    @PostMapping("/klient/saldo/wyplata/potwierdz")
    public String wyplataKrok2(@RequestParam String rachunek, Principal principal, RedirectAttributes flash) {
        try {
            long kwota = wyplaty.wyplac(principal.getName(), rachunek);
            flash.addFlashAttribute("komunikat", "Wypłata " + kwoty.zl(kwota)
                    + " zlecona. To wersja demonstracyjna: przelew nie jest wykonywany.");
            return "redirect:/klient/historia";
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            return "redirect:/klient/saldo";
        }
    }

    // ---------- Darowizna (KA3) ----------

    @PostMapping("/klient/saldo/darowizna")
    public String darowiznaKrok1(@RequestParam(required = false) Long fundacjaId, Principal principal,
                                 Model model, RedirectAttributes flash) {
        Fundacja f = fundacjaId == null ? null : fundacje.findById(fundacjaId).orElse(null);
        if (f == null) {
            flash.addFlashAttribute("bladFundacji", "Wybierz fundację z listy.");
            return "redirect:/klient/saldo";
        }
        model.addAttribute("rodzaj", "DAROWIZNA");
        model.addAttribute("fundacjaId", f.getId());
        model.addAttribute("odbiorca", f.getNazwa());
        model.addAttribute("saldoGroszy", saldo.saldoGroszy(principal.getName()));
        return "klient/potwierdz-saldo";
    }

    @PostMapping("/klient/saldo/darowizna/potwierdz")
    public String darowiznaKrok2(@RequestParam Long fundacjaId, Principal principal, RedirectAttributes flash) {
        try {
            long kwota = wyplaty.przekazFundacji(principal.getName(), fundacjaId);
            flash.addFlashAttribute("komunikat", "Dziękujemy! Przekazano " + kwoty.zl(kwota) + " fundacji.");
            return "redirect:/klient/historia";
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
            return "redirect:/klient/saldo";
        }
    }
}
