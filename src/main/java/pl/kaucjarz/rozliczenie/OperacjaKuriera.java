package pl.kaucjarz.rozliczenie;

import java.time.Instant;
import java.time.LocalDateTime;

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

import pl.kaucjarz.config.ZegarConfig;
import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.zlecenie.Zlecenie;

/**
 * Jedna operacja na saldzie kuriera, czyli na kwocie, którą kurier jest winny firmie (Z-10).
 * Działa jak saldo klienta: saldo = suma kwot, nigdy pole zmieniane ręcznie.
 * Paragon z punktu zwrotu zwiększa dług (kwota dodatnia), wpłata oznaczona przez admina go zmniejsza (ujemna).
 */
@Entity
@Table(name = "operacja_kuriera")
public class OperacjaKuriera {

    public enum Typ {
        PARAGON("Paragon z punktu zwrotu"),
        WPLATA("Wpłata do firmy (symulacja)");

        private final String etykieta;

        Typ(String etykieta) { this.etykieta = etykieta; }

        public String getEtykieta() { return etykieta; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kurier_id")
    private Konto kurier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Typ typ;

    /** Dodatnia: kurier ma oddać firmie. Ujemna: kurier oddał (wpłata). */
    @Column(name = "kwota_groszy", nullable = false)
    private long kwotaGroszy;

    /** Zlecenie, z którego pochodzi paragon (dla wpłaty puste). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zlecenie_id")
    private Zlecenie zlecenie;

    @Column(nullable = false)
    private Instant kiedy;

    protected OperacjaKuriera() {
        // wymagany przez JPA
    }

    public OperacjaKuriera(Konto kurier, Typ typ, long kwotaGroszy, Zlecenie zlecenie, Instant kiedy) {
        this.kurier = kurier;
        this.typ = typ;
        this.kwotaGroszy = kwotaGroszy;
        this.zlecenie = zlecenie;
        this.kiedy = kiedy;
    }

    public Long getId() { return id; }
    public Konto getKurier() { return kurier; }
    public Typ getTyp() { return typ; }
    public long getKwotaGroszy() { return kwotaGroszy; }
    public Zlecenie getZlecenie() { return zlecenie; }
    public Instant getKiedy() { return kiedy; }

    public LocalDateTime getKiedyLokalnie() {
        return LocalDateTime.ofInstant(kiedy, ZegarConfig.STREFA);
    }
}
