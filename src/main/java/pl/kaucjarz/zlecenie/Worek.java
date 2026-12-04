package pl.kaucjarz.zlecenie;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Worek ze zlecenia. Kod nadaje aplikacja przy zamówieniu (US-B2C-02), klient wypisuje go na worku [Z-6].
 * Kurier przy odbiorze zaznacza, które worki zabrał (US-KUR-02). Po kodzie hub łączy przeliczenie z klientem (US-ADM-02).
 */
@Entity
@Table(name = "worek")
public class Worek {

    /** Format kodu, np. KW-000123 [Z-6]. */
    public static final String FORMAT_KODU = "KW-\\d{6}";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 9)
    private String kod;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zlecenie_id")
    private Zlecenie zlecenie;

    /**
     * Stan odbioru: null = czeka na odbiór, true = kurier zabrał, false = kurier nie zabrał
     * (nie trafia do huba i nie blokuje rozliczenia, US-KUR-02 KA3).
     */
    @Column(name = "odebrany")
    private Boolean odebrany;

    /** Uwaga kuriera dla huba, np. „przepełniony” (KA4). Kurier nie liczy opakowań [Z-1]. */
    @Column(name = "notatka_dla_huba", length = 200)
    private String notatkaDlaHuba;

    // ----- Wynik przeliczenia w hubie (US-ADM-02 KA2). Puste, dopóki operator nie przeliczy. -----
    @Column(name = "przyjete_pet") private Integer przyjetePet;
    @Column(name = "przyjete_puszki") private Integer przyjetePuszki;
    @Column(name = "przyjete_szklo") private Integer przyjeteSzklo;
    @Column(name = "odrzucone_bez_znaku") private Integer odrzuconeBezZnaku;
    @Column(name = "odrzucone_zgniecione") private Integer odrzuconeZgniecione;
    @Column(name = "odrzucone_nieczytelny_kod") private Integer odrzuconeNieczytelnyKod;
    @Column(name = "przeliczono_at") private Instant przeliczonoAt;

    protected Worek() {
        // wymagany przez JPA
    }

    /** Worek nadany przy zamówieniu: czeka na odbiór. */
    public Worek(String kod, Zlecenie zlecenie) {
        this.kod = kod;
        this.zlecenie = zlecenie;
    }

    /** Skrót dla seeda i testów: worek już odebrany przez kuriera, z notatką dla huba (może być null). */
    public Worek(String kod, Zlecenie zlecenie, String notatkaDlaHuba) {
        this(kod, zlecenie);
        this.odebrany = true;
        this.notatkaDlaHuba = notatkaDlaHuba;
    }

    /** US-KUR-02 KA1: kurier zaznaczył ten worek. */
    public void oznaczOdebrany(String notatkaDlaHuba) {
        this.odebrany = true;
        this.notatkaDlaHuba = notatkaDlaHuba;
    }

    /** US-KUR-02 KA3: kurier nie zabrał tego worka. */
    public void oznaczNieodebrany() {
        this.odebrany = false;
    }

    /** Stan dla klienta (US-B2C-04 KA3). */
    public String getStan() {
        if (odebrany == null) return "czeka na odbiór";
        if (!odebrany) return "nieodebrany";
        return isPrzeliczony() ? "przeliczony" : "odebrany";
    }

    public boolean isOdebrany() { return Boolean.TRUE.equals(odebrany); }

    /** Zapis wyniku przeliczenia; wolno nadpisać, dopóki zlecenie nie jest ROZLICZONE (sprawdza serwis). */
    public void zapiszWynik(int pet, int puszki, int szklo, int bezZnaku, int zgniecione, int nieczytelny, Instant teraz) {
        this.przyjetePet = pet;
        this.przyjetePuszki = puszki;
        this.przyjeteSzklo = szklo;
        this.odrzuconeBezZnaku = bezZnaku;
        this.odrzuconeZgniecione = zgniecione;
        this.odrzuconeNieczytelnyKod = nieczytelny;
        this.przeliczonoAt = teraz;
    }

    public boolean isPrzeliczony() { return przeliczonoAt != null; }
    public Integer getPrzyjetePet() { return przyjetePet; }
    public Integer getPrzyjetePuszki() { return przyjetePuszki; }
    public Integer getPrzyjeteSzklo() { return przyjeteSzklo; }
    public Integer getOdrzuconeBezZnaku() { return odrzuconeBezZnaku; }
    public Integer getOdrzuconeZgniecione() { return odrzuconeZgniecione; }
    public Integer getOdrzuconeNieczytelnyKod() { return odrzuconeNieczytelnyKod; }
    public Instant getPrzeliczonoAt() { return przeliczonoAt; }

    public Long getId() { return id; }
    public String getKod() { return kod; }
    public Zlecenie getZlecenie() { return zlecenie; }
    public String getNotatkaDlaHuba() { return notatkaDlaHuba; }
}
