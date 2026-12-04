package pl.kaucjarz.rozliczenie;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Wersja cennika. Każda zmiana (US-ADM-03) to nowy wiersz; obowiązuje najnowszy.
 * Stare wiersze zostają, a stawka użyta w rozliczeniu i tak jest skopiowana do Rozliczenia (US-ADM-02 KA4).
 */
@Entity
@Table(name = "cennik")
public class Cennik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModelProwizji model;

    /** Dla STALA_ZA_SZTUKE: grosze za sztukę (10 = 0,10 zł). Dla PROCENT_OD_KAUCJI: procent 0–100. */
    @Column(nullable = false)
    private int stawka;

    @Column(name = "obowiazuje_od", nullable = false)
    private Instant obowiazujeOd;

    protected Cennik() {
        // wymagany przez JPA
    }

    public Cennik(ModelProwizji model, int stawka, Instant obowiazujeOd) {
        this.model = model;
        this.stawka = stawka;
        this.obowiazujeOd = obowiazujeOd;
    }

    public Long getId() { return id; }
    public ModelProwizji getModel() { return model; }
    public int getStawka() { return stawka; }
    public Instant getObowiazujeOd() { return obowiazujeOd; }
}
