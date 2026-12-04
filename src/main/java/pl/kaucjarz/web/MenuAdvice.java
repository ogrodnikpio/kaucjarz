package pl.kaucjarz.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Wygląd menu (bez nowego wymagania, uzupełnia US-B2C-04 KA7: menu na każdym ekranie).
 * Każdy widok dostaje "sciezka" (np. "/klient/historia"), żeby menu podświetliło bieżącą zakładkę.
 * Thymeleaf 3.1 nie daje szablonom dostępu do żądania, dlatego przekazujemy samą ścieżkę.
 */
@ControllerAdvice
public class MenuAdvice {

    @ModelAttribute("sciezka")
    public String sciezka(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
