package pl.kaucjarz.zlecenie;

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

/**
 * Jeden wpis w historii zlecenia: jaki status i kiedy (US-B2C-04 KA2: data każdego kroku).
 * Osobna tabela, bo zlecenie może przejść przez ten sam status kilka razy
 * (np. PRZYPISANE -> NIEODEBRANE -> PRZYPISANE).
 */
@Entity
@Table(name = "zmiana_statusu")
public class ZmianaStatusu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zlecenie_id")
    private Zlecenie zlecenie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusZlecenia status;

    @Column(nullable = false)
    private Instant kiedy;

    protected ZmianaStatusu() {
        // wymagany przez JPA
    }

    ZmianaStatusu(Zlecenie zlecenie, StatusZlecenia status, Instant kiedy) {
        this.zlecenie = zlecenie;
        this.status = status;
        this.kiedy = kiedy;
    }

    public StatusZlecenia getStatus() { return status; }
    public Instant getKiedy() { return kiedy; }
}
