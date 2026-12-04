package pl.kaucjarz.rozliczenie;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * Zatwierdzone rozliczenie zlecenia (US-ADM-02 KA4). Zapisujemy w nim wszystkie liczby i stawkę z chwili
 * zatwierdzenia, więc późniejsza zmiana cennika niczego tu nie zmienia (US-B2C-05 KA6).
 */
@Entity
@Table(name = "rozliczenie")
public class Rozliczenie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zlecenie_id", unique = true)
    private Zlecenie zlecenie;

    @Column(name = "przyjete_pet", nullable = false) private int przyjetePet;
    @Column(name = "przyjete_puszki", nullable = false) private int przyjetePuszki;
    @Column(name = "przyjete_szklo", nullable = false) private int przyjeteSzklo;
    @Column(name = "odrzucone_bez_znaku", nullable = false) private int odrzuconeBezZnaku;
    @Column(name = "odrzucone_zgniecione", nullable = false) private int odrzuconeZgniecione;
    @Column(name = "odrzucone_nieczytelny_kod", nullable = false) private int odrzuconeNieczytelnyKod;

    @Column(name = "brutto_groszy", nullable = false) private long bruttoGroszy;
    @Column(name = "prowizja_groszy", nullable = false) private long prowizjaGroszy;
    @Column(name = "netto_groszy", nullable = false) private long nettoGroszy;

    @Enumerated(EnumType.STRING)
    @Column(name = "model_prowizji", nullable = false, length = 20)
    private ModelProwizji modelProwizji;

    @Column(name = "stawka_prowizji", nullable = false)
    private int stawkaProwizji;

    @Column(name = "rozliczono_at", nullable = false)
    private Instant rozliczonoAt;

    // ----- Tylko dla rozliczeń w punkcie zwrotu (Z-10, US-KUR-04). W rozliczeniach z huba puste. -----

    /** Stawka kuriera z chwili rozliczenia, w groszach za sztukę (US-ADM-04 KA1). */
    @Column(name = "stawka_kuriera_groszy")
    private Integer stawkaKurieraGroszy;

    /** Ile kurier zatrzymał dla siebie (US-KUR-04 KA4). */
    @Column(name = "udzial_kuriera_groszy")
    private Long udzialKurieraGroszy;

    /** Nazwa pliku ze zdjęciem paragonu. Mock: samego pliku nie przechowujemy. */
    @Column(name = "paragon_plik", length = 255)
    private String paragonPlik;

    protected Rozliczenie() {
        // wymagany przez JPA
    }

    public Rozliczenie(Zlecenie zlecenie, Wynik w, int[] odrzuconePerPowod, Cennik cennik, Instant teraz) {
        this.zlecenie = zlecenie;
        this.przyjetePet = w.przyjete().get(TypOpakowania.PET);
        this.przyjetePuszki = w.przyjete().get(TypOpakowania.PUSZKA);
        this.przyjeteSzklo = w.przyjete().get(TypOpakowania.SZKLO);
        this.odrzuconeBezZnaku = odrzuconePerPowod[0];
        this.odrzuconeZgniecione = odrzuconePerPowod[1];
        this.odrzuconeNieczytelnyKod = odrzuconePerPowod[2];
        this.bruttoGroszy = w.bruttoGroszy();
        this.prowizjaGroszy = w.prowizjaGroszy();
        this.nettoGroszy = w.nettoGroszy();
        this.modelProwizji = cennik.getModel();
        this.stawkaProwizji = cennik.getStawka();
        this.rozliczonoAt = teraz;
    }

    /**
     * Rozliczenie paragonu z punktu zwrotu (US-KUR-04 KA4). Odrzuconych nie modelujemy (Won't), więc są 0.
     */
    public static Rozliczenie zPunktuZwrotu(Zlecenie zlecenie, Wynik w, Cennik cennik, int stawkaKuriera,
                                           long udzialKuriera, String paragonPlik, Instant teraz) {
        Rozliczenie r = new Rozliczenie(zlecenie, w, new int[3], cennik, teraz);
        r.stawkaKurieraGroszy = stawkaKuriera;
        r.udzialKurieraGroszy = udzialKuriera;
        r.paragonPlik = paragonPlik;
        return r;
    }

    /** Czy to rozliczenie z punktu zwrotu (klient widzi dopisek, US-KUR-04 KA8). */
    public boolean isZPunktuZwrotu() { return udzialKurieraGroszy != null; }

    /** Ile kurier ma oddać firmie z tego paragonu: brutto − udział (US-KUR-04 KA4). */
    public long getDoOddaniaGroszy() {
        return udzialKurieraGroszy == null ? 0 : bruttoGroszy - udzialKurieraGroszy;
    }

    public Integer getStawkaKurieraGroszy() { return stawkaKurieraGroszy; }
    public Long getUdzialKurieraGroszy() { return udzialKurieraGroszy; }
    public String getParagonPlik() { return paragonPlik; }

    public Map<TypOpakowania, Integer> getPrzyjete() {
        Map<TypOpakowania, Integer> m = new EnumMap<>(TypOpakowania.class);
        m.put(TypOpakowania.PET, przyjetePet);
        m.put(TypOpakowania.PUSZKA, przyjetePuszki);
        m.put(TypOpakowania.SZKLO, przyjeteSzklo);
        return m;
    }

    public int getPrzyjeteRazem() { return przyjetePet + przyjetePuszki + przyjeteSzklo; }
    public int getOdrzuconeRazem() { return odrzuconeBezZnaku + odrzuconeZgniecione + odrzuconeNieczytelnyKod; }

    public Long getId() { return id; }
    public Zlecenie getZlecenie() { return zlecenie; }
    public int getOdrzuconeBezZnaku() { return odrzuconeBezZnaku; }
    public int getOdrzuconeZgniecione() { return odrzuconeZgniecione; }
    public int getOdrzuconeNieczytelnyKod() { return odrzuconeNieczytelnyKod; }
    public long getBruttoGroszy() { return bruttoGroszy; }
    public long getProwizjaGroszy() { return prowizjaGroszy; }
    public long getNettoGroszy() { return nettoGroszy; }
    public ModelProwizji getModelProwizji() { return modelProwizji; }
    public int getStawkaProwizji() { return stawkaProwizji; }
    public Instant getRozliczonoAt() { return rozliczonoAt; }
}
