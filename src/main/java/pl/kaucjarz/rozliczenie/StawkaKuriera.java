package pl.kaucjarz.rozliczenie;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Wersja stawki kuriera za sztukę rozliczoną w punkcie zwrotu (US-ADM-04 KA1, Z-10).
 * Działa jak cennik: każda zmiana to nowy wiersz, obowiązuje najnowszy, a rozliczenie kopiuje stawkę do siebie.
 */
@Entity
@Table(name = "stawka_kuriera")
public class StawkaKuriera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Grosze za przyjętą sztukę (5 = 0,05 zł). */
    @Column(name = "groszy_za_sztuke", nullable = false)
    private int groszyZaSztuke;

    @Column(name = "obowiazuje_od", nullable = false)
    private Instant obowiazujeOd;

    protected StawkaKuriera() {
        // wymagany przez JPA
    }

    public StawkaKuriera(int groszyZaSztuke, Instant obowiazujeOd) {
        this.groszyZaSztuke = groszyZaSztuke;
        this.obowiazujeOd = obowiazujeOd;
    }

    public Long getId() { return id; }
    public int getGroszyZaSztuke() { return groszyZaSztuke; }
    public Instant getObowiazujeOd() { return obowiazujeOd; }
}
