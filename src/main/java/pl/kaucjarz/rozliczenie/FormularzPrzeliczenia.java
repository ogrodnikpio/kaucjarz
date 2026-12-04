package pl.kaucjarz.rozliczenie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Wynik przeliczenia jednego worka (US-ADM-02 KA2): liczby całkowite ≥ 0.
 * Górny limit 2000 tylko łapie literówki (60-litrowy worek to ok. 100–150 butelek).
 */
public class FormularzPrzeliczenia {

    private static final String KOMUNIKAT = "Liczba całkowita od 0 do 2000";

    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer pet = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer puszki = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer szklo = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer bezZnaku = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer zgniecione = 0;
    @NotNull(message = KOMUNIKAT) @Min(value = 0, message = KOMUNIKAT) @Max(value = 2000, message = KOMUNIKAT)
    private Integer nieczytelnyKod = 0;

    public Integer getPet() { return pet; }
    public void setPet(Integer pet) { this.pet = pet; }
    public Integer getPuszki() { return puszki; }
    public void setPuszki(Integer puszki) { this.puszki = puszki; }
    public Integer getSzklo() { return szklo; }
    public void setSzklo(Integer szklo) { this.szklo = szklo; }
    public Integer getBezZnaku() { return bezZnaku; }
    public void setBezZnaku(Integer bezZnaku) { this.bezZnaku = bezZnaku; }
    public Integer getZgniecione() { return zgniecione; }
    public void setZgniecione(Integer zgniecione) { this.zgniecione = zgniecione; }
    public Integer getNieczytelnyKod() { return nieczytelnyKod; }
    public void setNieczytelnyKod(Integer nieczytelnyKod) { this.nieczytelnyKod = nieczytelnyKod; }
}
