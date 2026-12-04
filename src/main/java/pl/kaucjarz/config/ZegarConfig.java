package pl.kaucjarz.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jedno źródło bieżącego czasu dla całej aplikacji (Dziennik decyzji, 2026-12-03).
 *
 * W kodzie zawsze używaj {@code LocalDateTime.now(clock)} / {@code Instant.now(clock)},
 * nigdy samego {@code now()}. Dzięki temu w testach i na prezentacji można podstawić
 * stały czas (np. "jest 19:59 dzień przed odbiorem") i sprawdzić reguły Z-5 i Z-9.
 */
@Configuration
public class ZegarConfig {

    public static final ZoneId STREFA = ZoneId.of("Europe/Warsaw");

    @Bean
    public Clock clock() {
        return Clock.system(STREFA);
    }
}
