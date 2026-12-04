package pl.kaucjarz.rozliczenie;

import java.util.Map;

/**
 * Wynik liczenia jednego zlecenia: przyjęte sztuki per typ, odrzucone i kwoty w groszach [Z-8].
 * Rekord to niezmienny „pojemnik na dane” z Javy 16+.
 */
public record Wynik(Map<TypOpakowania, Integer> przyjete, int odrzucone,
                   long bruttoGroszy, long prowizjaGroszy, long nettoGroszy) {

    public int przyjeteRazem() {
        return przyjete.values().stream().mapToInt(Integer::intValue).sum();
    }
}
