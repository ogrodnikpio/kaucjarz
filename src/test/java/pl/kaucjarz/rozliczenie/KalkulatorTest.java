package pl.kaucjarz.rozliczenie;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

/** Zwykłe testy jednostkowe (bez Springa) matematyki rozliczeń. */
class KalkulatorTest {

    @Test
    void b2c05_ka3_przykladZWymagan() {
        // 40 PET, 20 puszek, 5 szkła, prowizja 0,10 zł/szt.
        Wynik w = Kalkulator.policz(
                Map.of(TypOpakowania.PET, 40, TypOpakowania.PUSZKA, 20, TypOpakowania.SZKLO, 5),
                0, ModelProwizji.STALA_ZA_SZTUKE, 10);
        assertThat(w.bruttoGroszy()).isEqualTo(3500);    // 35,00 zł
        assertThat(w.prowizjaGroszy()).isEqualTo(650);   // 6,50 zł
        assertThat(w.nettoGroszy()).isEqualTo(2850);     // 28,50 zł
        assertThat(w.przyjeteRazem()).isEqualTo(65);
    }

    @Test
    void b2c05_ka4_odrzuconeNieZmieniajaKwot() {
        Map<TypOpakowania, Integer> przyjete = Map.of(TypOpakowania.PET, 10);
        Wynik bez = Kalkulator.policz(przyjete, 0, ModelProwizji.STALA_ZA_SZTUKE, 10);
        Wynik z = Kalkulator.policz(przyjete, 7, ModelProwizji.STALA_ZA_SZTUKE, 10);
        assertThat(z.bruttoGroszy()).isEqualTo(bez.bruttoGroszy());
        assertThat(z.prowizjaGroszy()).isEqualTo(bez.prowizjaGroszy());
        assertThat(z.odrzucone()).isEqualTo(7);
    }

    @Test
    void modelProcentowyZaokraglaDoGrosza() {
        // 3 PET = 1,50 zł; 15% = 22,5 gr -> 23 gr
        Wynik w = Kalkulator.policz(Map.of(TypOpakowania.PET, 3), 0, ModelProwizji.PROCENT_OD_KAUCJI, 15);
        assertThat(w.prowizjaGroszy()).isEqualTo(23);
        assertThat(w.nettoGroszy()).isEqualTo(127);
    }

    @Test
    void nettoNigdyUjemne() {
        // stawka 0,60 zł/szt. wyższa niż kaucja PET 0,50 zł (US-ADM-03 KA6)
        Wynik w = Kalkulator.policz(Map.of(TypOpakowania.PET, 2), 0, ModelProwizji.STALA_ZA_SZTUKE, 60);
        assertThat(w.nettoGroszy()).isZero();
        assertThat(w.prowizjaGroszy()).isEqualTo(100);
    }

    @Test
    void pustyWorek() {
        Wynik w = Kalkulator.policz(Map.of(), 3, ModelProwizji.STALA_ZA_SZTUKE, 10);
        assertThat(w.bruttoGroszy()).isZero();
        assertThat(w.nettoGroszy()).isZero();
    }

    @Test
    void formatowanieKwot() {
        Kwoty k = new Kwoty();
        assertThat(k.zl(2850)).isEqualTo("28,50 zł");
        assertThat(k.zl(5)).isEqualTo("0,05 zł");
        assertThat(k.stawka(ModelProwizji.STALA_ZA_SZTUKE, 10)).isEqualTo("0,10 zł/szt.");
    }
}
