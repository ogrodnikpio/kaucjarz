package pl.kaucjarz.web;

import java.security.Principal;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import pl.kaucjarz.powiadomienie.PowiadomienieService;

/**
 * Wspólne atrybuty dla górnego menu: bieżąca ścieżka (podświetlenie zakładki)
 * oraz licznik nieprzeczytanych powiadomień na ikonie dzwonka.
 */
@ControllerAdvice
public class MenuAdvice {

    private final PowiadomienieService powiadomienia;

    public MenuAdvice(PowiadomienieService powiadomienia) {
        this.powiadomienia = powiadomienia;
    }

    @ModelAttribute("sciezka")
    public String sciezka(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    @ModelAttribute("nieprzeczytanePowiadomienia")
    public long nieprzeczytanePowiadomienia(Principal principal) {
        return principal == null ? 0L : powiadomienia.liczbaNieprzeczytanych(principal.getName());
    }
}
