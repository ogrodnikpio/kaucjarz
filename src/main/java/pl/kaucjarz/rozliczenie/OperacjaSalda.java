package pl.kaucjarz.rozliczenie;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * Jedna operacja na saldzie klienta. Saldo = suma kwot wszystkich operacji (US-B2C-05, uwagi),
 * nigdy pole zmieniane ręcznie. Wpływ ma kwotę dodatnią; wypłata i darowizna (US-B2C-06) ujemną.
 */
@Entity
@Table(name = "operacja_salda")
public class OperacjaSalda {

    public enum Typ {
        WPLYW_Z_ROZLICZENIA("Rozliczenie zlecenia"),
        WYPLATA("Wypłata"),
        DAROWIZNA("Darowizna na fundację");

        private final String etykieta;

        Typ(String etykieta) { this.etykieta = etykieta; }

        public String getEtykieta() { return etykieta; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "klient_id")
    private Konto klient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Typ typ;

    @Column(name = "kwota_groszy", nullable = false)
    private long kwotaGroszy;

    /** Zlecenie, z którego pochodzi wpływ (dla wypłat puste). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zlecenie_id")
    private Zlecenie zlecenie;

    @Column(nullable = false)
    private Instant kiedy;

    /**
     * Komu poszły pieniądze (US-B2C-06 KA4): np. „rachunek •••• 1234” albo nazwa fundacji.
     * Z numeru rachunku zapisujemy tylko 4 ostatnie cyfry (minimum danych, RODO).
     */
    @Column(length = 150)
    private String odbiorca;

    /** Np. „Zlecona (symulacja)” dla wypłaty (US-B2C-06 KA1). Puste dla wpływów. */
    @Column(length = 40)
    private String status;

    protected OperacjaSalda() {
        // wymagany przez JPA
    }

    public OperacjaSalda(Konto klient, Typ typ, long kwotaGroszy, Zlecenie zlecenie, Instant kiedy) {
        this(klient, typ, kwotaGroszy, zlecenie, kiedy, null, null);
    }

    public OperacjaSalda(Konto klient, Typ typ, long kwotaGroszy, Zlecenie zlecenie, Instant kiedy,
                         String odbiorca, String status) {
        this.klient = klient;
        this.typ = typ;
        this.kwotaGroszy = kwotaGroszy;
        this.zlecenie = zlecenie;
        this.kiedy = kiedy;
        this.odbiorca = odbiorca;
        this.status = status;
    }

    public Long getId() { return id; }
    public Konto getKlient() { return klient; }
    public Typ getTyp() { return typ; }
    public long getKwotaGroszy() { return kwotaGroszy; }
    public Zlecenie getZlecenie() { return zlecenie; }
    public Instant getKiedy() { return kiedy; }
    public String getOdbiorca() { return odbiorca; }
    public String getStatus() { return status; }

    /** Czas operacji w polskiej strefie, do wyświetlenia. */
    public java.time.LocalDateTime getKiedyLokalnie() {
        return java.time.LocalDateTime.ofInstant(kiedy, pl.kaucjarz.config.ZegarConfig.STREFA);
    }
}
