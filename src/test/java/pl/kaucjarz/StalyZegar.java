package pl.kaucjarz;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Stały czas dla testów: czwartek 3.12.2026, 20:00 w Polsce.
 * Użycie: @Import(StalyZegar.class) na klasie testu.
 */
@TestConfiguration
public class StalyZegar {

    public static final Instant TERAZ = Instant.parse("2026-12-03T19:00:00Z");

    @Bean
    @Primary
    Clock stalyZegar() {
        return Clock.fixed(TERAZ, ZoneId.of("Europe/Warsaw"));
    }
}
