package pl.kaucjarz.konto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

/**
 * Czyste testy jednostkowe logiki konta firmowego B2B (US-B2B-01) — bez kontekstu Springa.
 */
class KontoFirmoweUnitTest {

    private static final Instant TERAZ = Instant.parse("2026-12-04T12:00:00Z");

    @Test
    void kontoFirmoweMaRoleKlientIFlagęFirmowe() {
        Konto firma = Konto.firmowe("biuro@fala.pl", "$2a$hash", "Kamil",
                "Kawiarnia Fala Sp. z o.o.", "5830001122", "ul. Grunwaldzka 100, Gdańsk", TERAZ);

        assertThat(firma.getRola()).isEqualTo(Rola.KLIENT);
        assertThat(firma.isAktywne()).isTrue();
        assertThat(firma.isFirmowe()).isTrue();
        assertThat(firma.getNazwaFirmy()).isEqualTo("Kawiarnia Fala Sp. z o.o.");
        assertThat(firma.getNip()).isEqualTo("5830001122");
        assertThat(firma.getNipSformatowany()).isEqualTo("583-000-11-22");
        assertThat(firma.getAdresFaktury()).isEqualTo("ul. Grunwaldzka 100, Gdańsk");
    }

    @Test
    void zwyklyKlientNieJestFirmowyDopokiNieDodaDanychFirmy() {
        Konto klient = new Konto("anna@example.com", "$2a$hash", "Anna", Rola.KLIENT, TERAZ);
        assertThat(klient.isFirmowe()).isFalse();
        assertThat(klient.getNipSformatowany()).isNull();

        klient.zapiszDaneFirmy("Studio Anna", "5831112233", "ul. Morska 12, Gdańsk");
        assertThat(klient.isFirmowe()).isTrue();
        assertThat(klient.getNipSformatowany()).isEqualTo("583-111-22-33");
    }

    @Test
    void normalizacjaIWalidacjaNipWFormularzuRejestracji() {
        assertThat(FormularzRejestracjiFirmy.normalizujNip("583-000-11-22")).isEqualTo("5830001122");
        assertThat(FormularzRejestracjiFirmy.normalizujNip(" 583 000 11 22 ")).isEqualTo("5830001122");
        assertThat(FormularzRejestracjiFirmy.normalizujNip(null)).isEmpty();

        FormularzRejestracjiFirmy poprawny = new FormularzRejestracjiFirmy();
        poprawny.setNip("583-000-11-22");
        assertThat(poprawny.isNipPoprawny()).isTrue();

        FormularzRejestracjiFirmy zaKrotki = new FormularzRejestracjiFirmy();
        zaKrotki.setNip("583-000");
        assertThat(zaKrotki.isNipPoprawny()).isFalse();

        FormularzRejestracjiFirmy zLiterami = new FormularzRejestracjiFirmy();
        zLiterami.setNip("583-ABC-11-22");
        assertThat(zLiterami.isNipPoprawny()).isFalse();
    }

    @Test
    void formularzDanychFirmyWypelniaSieZKontaIWalidujeNip() {
        Konto firma = Konto.firmowe("biuro@fala.pl", "$2a$hash", "Kamil",
                "Kawiarnia Fala", "5830001122", "ul. Grunwaldzka 100, Gdańsk", TERAZ);

        FormularzDanychFirmy f = FormularzDanychFirmy.zKonta(firma);
        assertThat(f.getNazwaFirmy()).isEqualTo("Kawiarnia Fala");
        assertThat(f.getNip()).isEqualTo("583-000-11-22");
        assertThat(f.getAdresFaktury()).isEqualTo("ul. Grunwaldzka 100, Gdańsk");
        assertThat(f.isNipPoprawny()).isTrue();

        f.setNip("123456789");
        assertThat(f.isNipPoprawny()).isFalse();
    }
}
