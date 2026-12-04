package pl.kaucjarz.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.StatusKonta;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.rozliczenie.PunktZwrotuService;
import pl.kaucjarz.rozliczenie.RozliczeniaKurierowService;
import pl.kaucjarz.rozliczenie.SaldoService;
import pl.kaucjarz.rozliczenie.StatystykiService;
import pl.kaucjarz.zlecenie.KursyKurieraService;
import pl.kaucjarz.zlecenie.WolneZleceniaService;

/**
 * Strony startowe trzech paneli (US-B2C-01 KA1, KA5).
 * Panel kuriera to od razu lista „Moje kursy” na dziś (US-KUR-01).
 */
@Controller
public class PanelController {

    private final KontoRepository konta;
    private final KursyKurieraService kursy;
    private final SaldoService saldo;
    private final PunktZwrotuService punkt;
    private final RozliczeniaKurierowService rozliczeniaKurierow;
    private final WolneZleceniaService wolne;
    private final StatystykiService statystyki;

    public PanelController(KontoRepository konta, KursyKurieraService kursy, SaldoService saldo,
                           PunktZwrotuService punkt, RozliczeniaKurierowService rozliczeniaKurierow,
                           WolneZleceniaService wolne, StatystykiService statystyki) {
        this.wolne = wolne;
        this.statystyki = statystyki;
        this.konta = konta;
        this.kursy = kursy;
        this.saldo = saldo;
        this.punkt = punkt;
        this.rozliczeniaKurierow = rozliczeniaKurierow;
    }

    /** Pulpit klienta z saldem (US-B2C-05 KA1) i danymi firmy dla kont B2B (US-B2B-01). */
    @GetMapping("/klient")
    public String pulpitKlienta(Principal principal, Model model) {
        konta.findByEmail(principal.getName()).ifPresent(k -> {
            model.addAttribute("imie", k.getImie());
            model.addAttribute("konto", k);
        });
        model.addAttribute("saldoGroszy", saldo.saldoGroszy(principal.getName()));
        return "klient/pulpit";
    }

    /** Historia rozliczeń i operacji na saldzie (US-B2C-05 KA2, KA6). */
    @GetMapping("/klient/historia")
    public String historia(Principal principal, Model model) {
        model.addAttribute("saldoGroszy", saldo.saldoGroszy(principal.getName()));
        model.addAttribute("historia", saldo.historia(principal.getName()));
        return "klient/historia";
    }

    @GetMapping("/kurier")
    public String panelKuriera(Principal principal, Model model) {
        dodajImie(principal, model);
        model.addAttribute("dzis", kursy.dzis());
        model.addAttribute("kursy", kursy.kursyNaDzis(principal.getName()));
        // US-KUR-04 KA3, KA6: paragony do rozliczenia i kwota do oddania firmie
        model.addAttribute("doRozliczenia", punkt.doRozliczenia(principal.getName()));
        model.addAttribute("saldoKurieraGroszy", rozliczeniaKurierow.saldoGroszy(principal.getName()));
        // US-KUR-05: licznik wolnych zleceń na kaflu
        model.addAttribute("liczbaWolnych", wolne.wolne(WolneZleceniaService.Filtr.BRAK).size());
        return "kurier/panel";
    }

    @GetMapping("/admin")
    public String panelAdmina(Principal principal, Model model) {
        dodajImie(principal, model);
        // US-KUR-03 KA4: licznik zgłoszeń kurierów przy przycisku „Kurierzy”
        model.addAttribute("zgloszeniaKurierow",
                konta.findByRolaAndStatusOrderByUtworzonoAt(Rola.KURIER, StatusKonta.OCZEKUJE).size());
        // Podstawowe KPI od razu na pulpicie admina (pełny widok pod /admin/statystyki)
        model.addAttribute("statystyki", statystyki.podsumowanie());
        return "admin/panel";
    }

    private void dodajImie(Principal principal, Model model) {
        konta.findByEmail(principal.getName())
                .ifPresent(k -> model.addAttribute("imie", k.getImie()));
    }
}
