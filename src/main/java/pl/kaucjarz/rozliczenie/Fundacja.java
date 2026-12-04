package pl.kaucjarz.rozliczenie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Fundacja, której klient może przekazać saldo (US-B2C-06 KA3). W seedzie tylko fikcyjne nazwy. */
@Entity
@Table(name = "fundacja")
public class Fundacja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String nazwa;

    @Column(length = 200)
    private String opis;

    protected Fundacja() {
        // wymagany przez JPA
    }

    public Fundacja(String nazwa, String opis) {
        this.nazwa = nazwa;
        this.opis = opis;
    }

    public Long getId() { return id; }
    public String getNazwa() { return nazwa; }
    public String getOpis() { return opis; }
}
