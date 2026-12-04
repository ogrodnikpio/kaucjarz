package pl.kaucjarz.rozliczenie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Liczby przyjętych sztuk przepisane przez kuriera z paragonu automatu (US-KUR-04 KA4, KA5).
 * Zdjęcie paragonu przychodzi osobno jako plik (MultipartFile) i sprawdza je PunktZwrotuService.
 * Górny limit 5000 łapie literówki (5 worków po 60 l to kilkaset sztuk).
 */
public class FormularzParagonu {

    private static final String KOMUNIKAT = "Liczba całkowita od 0 do 5000";

    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 5000, message = KOMUNIKAT)
    private Integer pet = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 5000, message = KOMUNIKAT)
    private Integer puszki = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 5000, message = KOMUNIKAT)
    private Integer szklo = 0;

    public Integer getPet() { return pet; }
    public void setPet(Integer pet) { this.pet = pet; }
    public Integer getPuszki() { return puszki; }
    public void setPuszki(Integer puszki) { this.puszki = puszki; }
    public Integer getSzklo() { return szklo; }
    public void setSzklo(Integer szklo) { this.szklo = szklo; }
}
