package pl.kaucjarz.rozliczenie;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.strefa.Strefa;
import pl.kaucjarz.zlecenie.OknoOdbioru;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * Czyste testy jednostkowe agregacji statystyk admina (bez kontekstu Springa).
 */
class StatystykiUnitTest {

    private static final Instant TERAZ = Instant.parse("2026-12-04T12:00:00Z");
    private static final LocalDate JUTRO = LocalDate.of(2026, 12, 5);

    @Test
    void pusteDaneZwracajaZeraIWszystkieStatusy() {
        StatystykiService.Podsumowanie s = StatystykiService.oblicz(List.of(), List.of(), List.of());

        assertThat(s.zleceniaRazem()).isZero();
        assertThat(s.zleceniaB2B()).isZero();
        assertThat(s.zleceniaWgStatusu()).hasSize(StatusZlecenia.values().length);
        assertThat(s.zleceniaWgStatusu().values()).allMatch(v -> v == 0L);
        assertThat(s.bruttoGroszy()).isZero();
        assertThat(s.zyskFirmyGroszy()).isZero();
        assertThat(s.przyjeteRazem()).isZero();
        assertThat(s.strefy()).isEmpty();
    }

    @Test
    void poprawnieSumujeFinanseOpakowaniaKontaIStrefy() {
        Konto b2c = new Konto("anna@example.com", "hash", "Anna", Rola.KLIENT, TERAZ);
        Konto b2b = Konto.firmowe("biuro@fala.pl", "hash", "Kamil",
                "Kawiarnia Fala", "5830001122", "ul. Grunwaldzka 100", TERAZ);
        Konto kurierAktywny = new Konto("marek@example.com", "hash", "Marek", Rola.KURIER, TERAZ);
        Konto kurierKandydat = Konto.kandydatNaKuriera("jan@example.com", "hash", "Jan", java.util.List.of("Gdańsk Wrzeszcz"), TERAZ);
        Konto admin = new Konto("admin@example.com", "hash", "Ola", Rola.ADMIN, TERAZ);

        Strefa wrzeszcz = new Strefa("Gdańsk Wrzeszcz", Set.of("80-233"));
        Strefa oliwa = new Strefa("Gdańsk Oliwa", Set.of("80-309"));

        Zlecenie z1 = new Zlecenie(b2c, wrzeszcz, "Grunwaldzka 1", "80-233", "Gdańsk", null,
                JUTRO, OknoOdbioru.OKNO_08_10, 2, null, TERAZ);
        z1.ustawStatusDemo(StatusZlecenia.ROZLICZONE, TERAZ, null);

        Zlecenie z2 = new Zlecenie(b2b, wrzeszcz, "Grunwaldzka 100", "80-233", "Gdańsk", null,
                JUTRO, OknoOdbioru.OKNO_10_12, 4, null, TERAZ);
        z2.ustawStatusDemo(StatusZlecenia.ROZLICZONE, TERAZ, null);

        Zlecenie z3 = new Zlecenie(b2b, oliwa, "Grunwaldzka 500", "80-309", "Gdańsk", null,
                JUTRO, OknoOdbioru.OKNO_12_14, 3, null, TERAZ);

        Cennik cennik = new Cennik(ModelProwizji.STALA_ZA_SZTUKE, 10, TERAZ);

        // Rozliczenie z huba: 40 PET + 20 puszek + 5 szkła = 65 szt., brutto 3500 gr, prowizja 650 gr, netto 2850 gr
        Map<TypOpakowania, Integer> sztukiHub = new EnumMap<>(TypOpakowania.class);
        sztukiHub.put(TypOpakowania.PET, 40);
        sztukiHub.put(TypOpakowania.PUSZKA, 20);
        sztukiHub.put(TypOpakowania.SZKLO, 5);
        Wynik wynikHub = Kalkulator.policz(sztukiHub, 3, cennik.getModel(), cennik.getStawka());
        Rozliczenie rHub = new Rozliczenie(z1, wynikHub, new int[] { 2, 1, 0 }, cennik, TERAZ);

        // Rozliczenie w punkcie zwrotu: 20 PET + 10 puszek = 30 szt., brutto 1500 gr, prowizja 300 gr, udział kuriera 150 gr
        Map<TypOpakowania, Integer> sztukiPunkt = new EnumMap<>(TypOpakowania.class);
        sztukiPunkt.put(TypOpakowania.PET, 20);
        sztukiPunkt.put(TypOpakowania.PUSZKA, 10);
        sztukiPunkt.put(TypOpakowania.SZKLO, 0);
        Wynik wynikPunkt = Kalkulator.policz(sztukiPunkt, 0, cennik.getModel(), cennik.getStawka());
        Rozliczenie rPunkt = Rozliczenie.zPunktuZwrotu(z2, wynikPunkt, cennik, 5, 150, "paragon.jpg", TERAZ);

        StatystykiService.Podsumowanie s = StatystykiService.oblicz(
                List.of(z1, z2, z3),
                List.of(rHub, rPunkt),
                List.of(b2c, b2b, kurierAktywny, kurierKandydat, admin));

        // Zlecenia
        assertThat(s.zleceniaRazem()).isEqualTo(3);
        assertThat(s.zleceniaB2B()).isEqualTo(2);
        assertThat(s.zleceniaWgStatusu().get(StatusZlecenia.ROZLICZONE)).isEqualTo(2);
        assertThat(s.zleceniaWgStatusu().get(StatusZlecenia.ZAMOWIONE)).isEqualTo(1);

        // Finanse: brutto 5000, prowizja 950, udział kurierów 150 -> zysk firmy 800, netto klientów 4050
        assertThat(s.bruttoGroszy()).isEqualTo(5000);
        assertThat(s.prowizjaGroszy()).isEqualTo(950);
        assertThat(s.udzialKurierowGroszy()).isEqualTo(150);
        assertThat(s.zyskFirmyGroszy()).isEqualTo(800);
        assertThat(s.nettoKlientowGroszy()).isEqualTo(4050);

        // Opakowania
        assertThat(s.przyjetePet()).isEqualTo(60);
        assertThat(s.przyjetePuszki()).isEqualTo(30);
        assertThat(s.przyjeteSzklo()).isEqualTo(5);
        assertThat(s.przyjeteRazem()).isEqualTo(95);
        assertThat(s.odrzuconeRazem()).isEqualTo(3);

        // Konta
        assertThat(s.klienciB2C()).isEqualTo(1);
        assertThat(s.klienciB2B()).isEqualTo(1);
        assertThat(s.kurierzyAktywni()).isEqualTo(1);
        assertThat(s.kurierzyOczekujacy()).isEqualTo(1);

        // Strefy posortowane malejąco po liczbie zleceń
        assertThat(s.strefy()).containsExactly(
                new StatystykiService.StatystykaStrefy("Gdańsk Wrzeszcz", 2, 2),
                new StatystykiService.StatystykaStrefy("Gdańsk Oliwa", 1, 0)
        );
    }
}
