package pl.kaucjarz.zlecenie;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * Dane z formularza „Zamów odbiór” (US-B2C-02 KA1).
 * Proste reguły są tu w adnotacjach. Reguły zależne od bazy i czasu
 * (strefa, dozwolone daty) sprawdza ZamowienieService.
 */
public class FormularzZamowienia {

    @NotBlank(message = "Podaj ulicę i numer")
    @Size(max = 120, message = "Najwyżej 120 znaków")
    private String ulica;

    @NotBlank(message = "Podaj kod pocztowy")
    @Pattern(regexp = "\\d{2}-\\d{3}", message = "Kod pocztowy w formacie NN-NNN, np. 80-233")
    private String kodPocztowy;

    @NotBlank(message = "Podaj miasto")
    @Size(max = 60, message = "Najwyżej 60 znaków")
    private String miasto = "Gdańsk";

    @Size(max = 300, message = "Najwyżej 300 znaków")
    private String uwagiDlaKuriera;

    @NotNull(message = "Wybierz dzień odbioru")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataOdbioru;

    @NotNull(message = "Wybierz okno odbioru")
    private OknoOdbioru okno;

    // KA4: 1–5 worków [Z-5]
    @NotNull(message = "Podaj liczbę worków")
    @Min(value = 1, message = "Liczba worków od 1 do 5")
    @Max(value = 5, message = "Liczba worków od 1 do 5")
    private Integer liczbaWorkow = 1;

    // pole opcjonalne; górny limit tylko chroni przed literówką (5 worków po 60 l to kilkaset sztuk)
    @Min(value = 1, message = "Podaj liczbę większą od zera albo zostaw puste")
    @Max(value = 2000, message = "To za dużo jak na 5 worków")
    private Integer szacowanaLiczbaOpakowan;

    // KA5 (i US-B2C-07 KA3)
    @AssertTrue(message = "Potwierdź, że worki są przygotowane zgodnie z instrukcją")
    private boolean workiPrzygotowane;

    // US-B2C-10 KA1, KA3: domyślnie zaznaczone, żeby następnym razem nie wpisywać adresu
    private boolean zapamietajAdres = true;

    private static String przytnij(String s) { return s == null ? null : s.trim(); }

    public String getUlica() { return ulica; }
    public void setUlica(String ulica) { this.ulica = przytnij(ulica); }
    public String getKodPocztowy() { return kodPocztowy; }
    public void setKodPocztowy(String kodPocztowy) { this.kodPocztowy = przytnij(kodPocztowy); }
    public String getMiasto() { return miasto; }
    public void setMiasto(String miasto) { this.miasto = przytnij(miasto); }
    public String getUwagiDlaKuriera() { return uwagiDlaKuriera; }
    public void setUwagiDlaKuriera(String uwagiDlaKuriera) { this.uwagiDlaKuriera = przytnij(uwagiDlaKuriera); }
    public LocalDate getDataOdbioru() { return dataOdbioru; }
    public void setDataOdbioru(LocalDate dataOdbioru) { this.dataOdbioru = dataOdbioru; }
    public OknoOdbioru getOkno() { return okno; }
    public void setOkno(OknoOdbioru okno) { this.okno = okno; }
    public Integer getLiczbaWorkow() { return liczbaWorkow; }
    public void setLiczbaWorkow(Integer liczbaWorkow) { this.liczbaWorkow = liczbaWorkow; }
    public Integer getSzacowanaLiczbaOpakowan() { return szacowanaLiczbaOpakowan; }
    public void setSzacowanaLiczbaOpakowan(Integer v) { this.szacowanaLiczbaOpakowan = v; }
    public boolean isWorkiPrzygotowane() { return workiPrzygotowane; }
    public void setWorkiPrzygotowane(boolean workiPrzygotowane) { this.workiPrzygotowane = workiPrzygotowane; }
    public boolean isZapamietajAdres() { return zapamietajAdres; }
    public void setZapamietajAdres(boolean zapamietajAdres) { this.zapamietajAdres = zapamietajAdres; }
}
