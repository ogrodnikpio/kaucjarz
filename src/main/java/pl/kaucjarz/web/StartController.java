package pl.kaucjarz.web;

import java.util.Map;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import pl.kaucjarz.rozliczenie.Cennik;
import pl.kaucjarz.rozliczenie.Kalkulator;
import pl.kaucjarz.rozliczenie.PrzeliczenieService;
import pl.kaucjarz.rozliczenie.TypOpakowania;
import pl.kaucjarz.strefa.StrefaService;

/**
 * Strona główna "/".
 * Gość widzi stronę startową (US-B2C-09) ze sprawdzaniem strefy (US-B2C-03).
 * Zalogowany trafia od razu do panelu swojej roli.
 */
@Controller
public class StartController {

    private final StrefaService strefy;
    private final PrzeliczenieService przeliczenie;

    public StartController(StrefaService strefy, PrzeliczenieService przeliczenie) {
        this.strefy = strefy;
        this.przeliczenie = przeliczenie;
    }

    @GetMapping("/")
    public String start(@RequestParam(required = false) String kod, Authentication auth, Model model) {
        if (auth != null && !(auth instanceof AnonymousAuthenticationToken)) {
            return przekierowanieDoPanelu(auth);
        }
        if (kod != null) {
            sprawdzStrefe(kod.trim(), model);
        }
        // US-B2C-09 KA3: aktualny cennik i przykład liczony tym samym kalkulatorem co w hubie
        Cennik cennik = przeliczenie.aktualnyCennik();
        model.addAttribute("cennik", cennik);
        model.addAttribute("przyklad", Kalkulator.policz(
                Map.of(TypOpakowania.PET, 40, TypOpakowania.PUSZKA, 20, TypOpakowania.SZKLO, 5), 0,
                cennik.getModel(), cennik.getStawka()));
        model.addAttribute("dzielnice", strefy.nazwyAktywnychStref());
        return "start";
    }

    /** US-B2C-03 KA1–KA4. Wynik trafia do szablonu jako "wynik": OK, POZA albo FORMAT. */
    private void sprawdzStrefe(String kod, Model model) {
        model.addAttribute("kod", kod);
        if (!StrefaService.poprawnyFormat(kod)) {
            model.addAttribute("wynik", "FORMAT");                        // KA3
            return;
        }
        strefy.strefaDlaKodu(kod).ifPresentOrElse(
                strefa -> {                                               // KA1
                    model.addAttribute("wynik", "OK");
                    model.addAttribute("strefa", strefa.getNazwa());
                },
                () -> {                                                   // KA2, KA4
                    model.addAttribute("wynik", "POZA");
                    model.addAttribute("obslugiwane", strefy.nazwyAktywnychStref());
                });
    }

    private String przekierowanieDoPanelu(Authentication auth) {
        if (maRole(auth, "ROLE_ADMIN")) {
            return "redirect:/admin";
        }
        if (maRole(auth, "ROLE_KURIER")) {
            return "redirect:/kurier";
        }
        return "redirect:/klient";
    }

    private boolean maRole(Authentication auth, String rola) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(rola::equals);
    }
}
