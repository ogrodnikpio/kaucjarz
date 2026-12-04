package pl.kaucjarz.rozliczenie;

import java.util.EnumMap;
import java.util.Map;

/**
 * Czysta matematyka rozliczenia, bez bazy i Springa, więc łatwo ją przetestować (US-B2C-05 KA3, KA4).
 * brutto = suma (przyjęte sztuki × kaucja), prowizja według cennika, netto = brutto − prowizja.
 * Odrzucone sztuki nie zmieniają ani brutto, ani prowizji [Z-3].
 */
public final class Kalkulator {

    private Kalkulator() {
    }

    public static Wynik policz(Map<TypOpakowania, Integer> przyjete, int odrzucone,
                               ModelProwizji model, int stawka) {
        Map<TypOpakowania, Integer> kopia = new EnumMap<>(TypOpakowania.class);
        for (TypOpakowania t : TypOpakowania.values()) {
            kopia.put(t, przyjete.getOrDefault(t, 0));
        }
        long brutto = 0;
        int sztuk = 0;
        for (var e : kopia.entrySet()) {
            brutto += (long) e.getValue() * e.getKey().getKaucjaGroszy();
            sztuk += e.getValue();
        }
        long prowizja = switch (model) {
            case STALA_ZA_SZTUKE -> (long) sztuk * stawka;
            // zaokrąglenie do pełnego grosza „połówki w górę”: (x * p + 50) / 100
            case PROCENT_OD_KAUCJI -> (brutto * stawka + 50) / 100;
        };
        // klient nigdy nie dostaje ujemnej kwoty (US-ADM-03 KA6)
        prowizja = Math.min(prowizja, brutto);
        return new Wynik(kopia, odrzucone, brutto, prowizja, brutto - prowizja);
    }

    /**
     * Udział kuriera przy rozliczeniu w punkcie zwrotu (Z-10, US-ADM-04): stawka × przyjęte sztuki,
     * ale nie więcej niż kaucja brutto, więc dług kuriera nigdy nie jest ujemny.
     * Udział pochodzi z prowizji firmy, więc kwota netto klienta się nie zmienia (decyzja Piotra 2026-12-04).
     */
    public static long udzialKuriera(int sztuk, int stawkaGroszy, long bruttoGroszy) {
        return Math.min((long) sztuk * stawkaGroszy, bruttoGroszy);
    }
}
