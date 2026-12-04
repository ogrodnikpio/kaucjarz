package pl.kaucjarz.powiadomienie;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * Czyste testy jednostkowe encji Powiadomienie (bez kontekstu Springa).
 */
class PowiadomienieUnitTest {

    @Test
    void nowePowiadomienieJestNieprzeczytaneIMoznaJeOznaczyc() {
        Instant teraz = Instant.parse("2026-12-04T11:30:00Z");
        Powiadomienie p = new Powiadomienie("anna@example.com", "Kurier przypisany", "/klient/zlecenia/1", teraz);

        assertThat(p.getOdbiorcaEmail()).isEqualTo("anna@example.com");
        assertThat(p.getTresc()).isEqualTo("Kurier przypisany");
        assertThat(p.getLink()).isEqualTo("/klient/zlecenia/1");
        assertThat(p.isPrzeczytane()).isFalse();
        assertThat(p.getUtworzonoLokalnie()).isEqualTo(LocalDateTime.of(2026, 12, 4, 12, 30));

        p.oznaczPrzeczytane();
        assertThat(p.isPrzeczytane()).isTrue();
    }
}
