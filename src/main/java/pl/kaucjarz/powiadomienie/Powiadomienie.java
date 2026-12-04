package pl.kaucjarz.powiadomienie;

import java.time.Instant;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import pl.kaucjarz.config.ZegarConfig;

/**
 * Powiadomienie w aplikacji (mock powiadomień z sekcji 6 wymagań).
 * Zapisujemy adres e-mail odbiorcy zamiast klucza obcego, żeby moduł był prosty i niezależny.
 */
@Entity
@Table(name = "powiadomienie", indexes = @Index(name = "idx_powiadomienie_odbiorca", columnList = "odbiorca_email"))
public class Powiadomienie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "odbiorca_email", nullable = false, length = 254)
    private String odbiorcaEmail;

    @Column(nullable = false, length = 300)
    private String tresc;

    /** Opcjonalny adres w aplikacji, np. /klient/zlecenia/5. */
    @Column(length = 200)
    private String link;

    @Column(nullable = false)
    private boolean przeczytane;

    @Column(name = "utworzono_at", nullable = false)
    private Instant utworzonoAt;

    protected Powiadomienie() {
        // wymagany przez JPA
    }

    public Powiadomienie(String odbiorcaEmail, String tresc, String link, Instant teraz) {
        this.odbiorcaEmail = odbiorcaEmail;
        this.tresc = tresc;
        this.link = link;
        this.przeczytane = false;
        this.utworzonoAt = teraz;
    }

    public void oznaczPrzeczytane() {
        this.przeczytane = true;
    }

    public Long getId() { return id; }
    public String getOdbiorcaEmail() { return odbiorcaEmail; }
    public String getTresc() { return tresc; }
    public String getLink() { return link; }
    public boolean isPrzeczytane() { return przeczytane; }
    public Instant getUtworzonoAt() { return utworzonoAt; }

    public LocalDateTime getUtworzonoLokalnie() {
        return LocalDateTime.ofInstant(utworzonoAt, ZegarConfig.STREFA);
    }
}
