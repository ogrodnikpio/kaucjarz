package pl.kaucjarz.web;

import java.security.Principal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pl.kaucjarz.config.ZegarConfig;
import pl.kaucjarz.rozliczenie.RozliczenieRepository;
import pl.kaucjarz.zlecenie.AnulowanieService;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** „Moje zlecenia”, szczegóły zlecenia (US-B2C-04) i anulowanie (US-B2C-08). */
@Controller
public class ZleceniaKlientaController {

    /** Jeden krok na osi statusów, gotowy do wyświetlenia w szablonie. */
    public record KrokOsi(StatusZlecenia status, boolean osiagniety, boolean aktualny, LocalDateTime kiedy) { }

    private final ZlecenieRepository zlecenia;
    private final AnulowanieService anulowanie;
    private final WorekRepository worki;
    private final RozliczenieRepository rozliczenia;

    public ZleceniaKlientaController(ZlecenieRepository zlecenia, AnulowanieService anulowanie,
                                     WorekRepository worki, RozliczenieRepository rozliczenia) {
        this.rozliczenia = rozliczenia;
        this.zlecenia = zlecenia;
        this.anulowanie = anulowanie;
        this.worki = worki;
    }

    /** US-B2C-04 KA1, US-B2C-08 KA5: lista od najnowszych, anulowane też widać. */
    @GetMapping("/klient/zlecenia")
    public String lista(Principal principal, Model model) {
        model.addAttribute("zlecenia", zlecenia.findByKlientEmailOrderByZamowionoAtDescIdDesc(principal.getName()));
        return "klient/zlecenia";
    }

    /** US-B2C-04 KA2, KA5, KA6 i stan przycisku anulowania (US-B2C-08 KA1, KA3, KA4). */
    @GetMapping("/klient/zlecenia/{id}")
    public String szczegoly(@PathVariable Long id, Principal principal, Model model) {
        Zlecenie z = zlecenia.findByIdAndKlientEmail(id, principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Nie Twoje zlecenie"));   // KA6
        model.addAttribute("zlecenie", z);
        model.addAttribute("os", osStatusow(z));
        model.addAttribute("worki", worki.findByZlecenieIdOrderByKod(z.getId()));   // KA3
        model.addAttribute("rozliczenie", rozliczenia.findByZlecenieId(z.getId()).orElse(null));   // KA4
        model.addAttribute("anulowano", z.kiedyStatus(StatusZlecenia.ANULOWANE).map(this::lokalnie).orElse(null));
        // przycisk: pokazany tylko dla ZAMOWIONE/PRZYPISANE (KA4), aktywny tylko przed terminem (KA3)
        model.addAttribute("pokazAnuluj", z.getStatus().pozwalaNaAnulowanie());
        model.addAttribute("moznaAnulowac", anulowanie.moznaAnulowac(z));
        model.addAttribute("terminAnulowania", anulowanie.terminAnulowania(z));
        return "klient/zlecenie";
    }

    /** US-B2C-08 KA1, KA6. Formularz wysyła POST dopiero po potwierdzeniu w okienku. */
    @PostMapping("/klient/zlecenia/{id}/anuluj")
    public String anuluj(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        try {
            Zlecenie z = anulowanie.anuluj(id, principal.getName());
            flash.addFlashAttribute("komunikat", "Zlecenie " + z.getNumer() + " zostało anulowane.");
        } catch (IllegalStateException e) {
            // np. ktoś miał stronę otwartą od 19:55 i kliknął po 20:00
            flash.addFlashAttribute("blad", "Tego zlecenia nie można już anulować.");
        }
        return "redirect:/klient/zlecenia/" + id;
    }

    private List<KrokOsi> osStatusow(Zlecenie z) {
        int aktualnyKrok = z.getStatus().krokNaOsi();   // -1 dla ANULOWANE
        int ostatniOsiagniety = aktualnyKrok >= 0 ? aktualnyKrok
                // anulowane: zaznaczamy kroki, które zlecenie zdążyło przejść
                : StatusZlecenia.OS.stream().filter(s -> z.kiedyStatus(s).isPresent())
                        .mapToInt(StatusZlecenia.OS::indexOf).max().orElse(0);
        return StatusZlecenia.OS.stream().map(s -> {
            int i = StatusZlecenia.OS.indexOf(s);
            return new KrokOsi(s, i <= ostatniOsiagniety, i == aktualnyKrok,
                    i <= ostatniOsiagniety ? z.kiedyStatus(s).map(this::lokalnie).orElse(null) : null);
        }).toList();
    }

    private LocalDateTime lokalnie(Instant i) {
        return LocalDateTime.ofInstant(i, ZegarConfig.STREFA);
    }
}
