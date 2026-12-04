package pl.kaucjarz.strefa;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * Strefa obsługi = nazwa (np. dzielnica) + lista kodów pocztowych [Z-4].
 * Tabele: STREFA i STREFA_KOD (jeden wiersz na każdy kod).
 * Wyłączona strefa (aktywna = false) blokuje nowe zamówienia na swoje kody (US-B2C-03 KA4).
 */
@Entity
@Table(name = "strefa")
public class Strefa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nazwa;

    @Column(nullable = false)
    private boolean aktywna = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "strefa_kod", joinColumns = @JoinColumn(name = "strefa_id"))
    @Column(name = "kod_pocztowy", nullable = false, length = 6)
    private Set<String> kody = new LinkedHashSet<>();

    protected Strefa() {
        // wymagany przez JPA
    }

    public Strefa(String nazwa, Set<String> kody) {
        this.nazwa = nazwa;
        this.kody = new LinkedHashSet<>(kody);
    }

    /** US-ADM-03 KA4: wyłączona strefa blokuje nowe zamówienia na swoje kody. */
    public void wylacz() { this.aktywna = false; }

    /** Ponowne włączenie; sprawdzenie konfliktu kodów robi StrefyAdminService (KA5). */
    public void wlacz() { this.aktywna = true; }

    public Long getId() { return id; }
    public String getNazwa() { return nazwa; }
    public boolean isAktywna() { return aktywna; }
    public Set<String> getKody() { return kody; }

    /** Kody po kolei, do wyświetlania (baza nie gwarantuje kolejności zbioru). */
    public List<String> getKodyPosortowane() { return kody.stream().sorted().toList(); }
}
