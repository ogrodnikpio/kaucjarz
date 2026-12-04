package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

/**
 * Czyste testy jednostkowe edycji profilu i walidacji zmiany hasła (bez kontekstu Springa).
 */
class ProfilUnitTest {

    @Test
    void kontoPozwalaZmienicImieIHashHasla() {
        Konto k = new Konto("anna@example.com", "$2a$stary", "Anna", Rola.KLIENT, Instant.parse("2026-12-04T12:00:00Z"));
        k.zmienImie("Ania");
        k.zmienHasloHash("$2a$nowy");

        assertThat(k.getImie()).isEqualTo("Ania");
        assertThat(k.getHasloHash()).isEqualTo("$2a$nowy");
    }

    @Test
    void formularzZmianyHaslaSprawdzaZgodnoscILimitBajtowBcrypt() {
        FormularzZmianyHasla f = new FormularzZmianyHasla();
        f.setNoweHaslo("nowehaslo123");
        f.setPowtorzHaslo("nowehaslo123");
        assertThat(f.isHaslaZgodne()).isTrue();
        assertThat(f.isNoweHasloMiesciSieWBcrypt()).isTrue();

        f.setPowtorzHaslo("innehaslo123");
        assertThat(f.isHaslaZgodne()).isFalse();

        f.setNoweHaslo("ż".repeat(40));   // 80 bajtów UTF-8 > 72
        assertThat(f.isNoweHasloMiesciSieWBcrypt()).isFalse();
    }
}
