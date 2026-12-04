package pl.kaucjarz.config;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

/** Aplikacja jest tylko po polsku: daty zawsze jak "piątek, 4 grudnia", niezależnie od przeglądarki. */
@Configuration
public class JezykConfig {

    public static final Locale POLSKI = Locale.of("pl", "PL");

    @Bean
    public LocaleResolver localeResolver() {
        return new FixedLocaleResolver(POLSKI);
    }
}
