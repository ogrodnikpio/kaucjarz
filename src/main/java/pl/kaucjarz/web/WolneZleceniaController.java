package pl.kaucjarz.web;

import java.security.Principal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import pl.kaucjarz.strefa.StrefaRepository;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.WolneZleceniaService;
import pl.kaucjarz.zlecenie.WolneZleceniaService.Filtr;
import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * „Wolne zlecenia” dla kuriera (US-KUR-05): lista z filtrami, „Biorę”, „Rezygnuję”.
 * Adresy /kurier/** są tylko dla roli KURIER (SecurityConfig); aktywność konta sprawdza serwis (KA5).
 */
@Controller
public class WolneZleceniaController {

    private final WolneZleceniaService wolne;
    private final StrefaRepository strefy;

    public WolneZleceniaController(WolneZleceniaService wolne, StrefaRepository strefy) {
        this.wolne = wolne;
        this.strefy = strefy;
    }

    /** KA1, KA2, KA6. */
    @GetMapping("/kurier/wolne")
    public String lista(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dzien,
                        @RequestParam(required = false) Long strefaId,
                        @RequestParam(required = false) OknoOdbioru okno,
                        Principal principal, Model model) {
        Filtr filtr = new Filtr(dzien, strefaId, okno);
        model.addAttribute("filtr", filtr);
        model.addAttribute("filtrUstawiony", dzien != null || strefaId != null || okno != null);
        model.addAttribute("wolne", wolne.wolne(filtr));
        model.addAttribute("moje", wolne.mojeNaKolejneDni(principal.getName()));
        model.addAttribute("dni", wolne.dniDoFiltra());
        model.addAttribute("strefy", strefy.findAllByOrderByNazwa());
        model.addAttribute("okna", OknoOdbioru.values());
        return "kurier/wolne";
    }

    /** KA3–KA5. Po zapisie wracamy na listę z tymi samymi filtrami. */
    @PostMapping("/kurier/wolne/{id}/wez")
    public String wez(@PathVariable Long id,
                      @RequestParam(required = false) String dzien,
                      @RequestParam(required = false) String strefaId,
                      @RequestParam(required = false) String okno,
                      Principal principal, RedirectAttributes flash) {
        try {
            Zlecenie z = wolne.wez(id, principal.getName());
            flash.addFlashAttribute("komunikat", z.getNumer() + " jest Twoje: "
                    + z.getUlica() + ", " + z.getKodPocztowy() + " " + z.getMiasto() + ".");
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());   // KA4: „Ktoś był szybszy…”
        }
        return "redirect:" + UriComponentsBuilder.fromPath("/kurier/wolne")
                .queryParamIfPresent("dzien", niePuste(dzien))
                .queryParamIfPresent("strefaId", niePuste(strefaId))
                .queryParamIfPresent("okno", niePuste(okno))
                .build().toUriString();
    }

    /** KA7, KA8. Zlecenie innego kuriera kończy się odmową dostępu (AccessDeniedException -> 403). */
    @PostMapping("/kurier/zlecenia/{id}/rezygnuj")
    public String zrezygnuj(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        try {
            Zlecenie z = wolne.zrezygnuj(id, principal.getName());
            flash.addFlashAttribute("komunikat", "Zrezygnowano z " + z.getNumer() + ". Zlecenie wróciło na listę wolnych.");
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("blad", e.getMessage());
        }
        return "redirect:/kurier/wolne";
    }

    private static java.util.Optional<String> niePuste(String s) {
        return s == null || s.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(s);
    }
}
