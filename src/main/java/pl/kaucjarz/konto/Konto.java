package pl.kaucjarz.konto;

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
 * Konto użytkownika (klient, kurier lub admin). Tabela KONTO w bazie H2.
 * US-B2C-01. Zbieramy minimum danych (RODO, sekcja 6): e-mail, imię, hash hasła, data zgody.
 */
@Entity
@Table(name = "konto")
public class Konto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Zawsze małymi literami; unikalny w bazie (KA2). */
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /** Hash BCrypt, nigdy jawne hasło (KA6). */
    @Column(name = "haslo_hash", nullable = false, length = 100)
    private String hasloHash;

    @Column(nullable = false, length = 50)
    private String imie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rola rola;

    /** Kiedy użytkownik zaakceptował politykę prywatności (KA1, KA3). */
    @Column(name = "zgoda_polityka_at", nullable = false)
    private Instant zgodaPolitykaAt;

    @Column(name = "utworzono_at", nullable = false)
    private Instant utworzonoAt;

    /**
     * US-KUR-03: czy można się logować. Puste (stare wiersze z bazy sprzed tej zmiany) = aktywne.
     */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StatusKonta status = StatusKonta.AKTYWNE;

    /** US-KUR-03 KA1: dzielnica, w której kandydat chce jeździć (tylko informacja dla admina). */
    @Column(name = "strefa_kuriera", length = 80)
    private String strefaKuriera;

    /*
     * US-B2C-10: jeden zapamiętany adres odbioru klienta. Wszystkie pola puste = brak adresu.
     * Zlecenie ma własną kopię adresu, więc zmiana tutaj nie rusza złożonych zleceń.
     */
    @Column(name = "adres_ulica", length = 120)
    private String adresUlica;

    @Column(name = "adres_kod_pocztowy", length = 6)
    private String adresKodPocztowy;

    @Column(name = "adres_miasto", length = 60)
    private String adresMiasto;

    @Column(name = "adres_uwagi", length = 300)
    private String adresUwagi;

    /*
     * US-B2B-01: dane firmowe do faktury. Puste = zwykły klient indywidualny (B2C).
     * NIP przechowujemy jako same 10 cyfr (bez kresek i spacji).
     */
    @Column(name = "nazwa_firmy", length = 120)
    private String nazwaFirmy;

    @Column(name = "nip", length = 10)
    private String nip;

    @Column(name = "adres_faktury", length = 200)
    private String adresFaktury;

    protected Konto() {
        // wymagany przez JPA
    }

    public Konto(String email, String hasloHash, String imie, Rola rola, Instant teraz) {
        this.email = email;
        this.hasloHash = hasloHash;
        this.imie = imie;
        this.rola = rola;
        this.zgodaPolitykaAt = teraz;
        this.utworzonoAt = teraz;
    }

    /** US-KUR-03 KA1: kandydat na kuriera; konto nieaktywne, dopóki admin nie zaakceptuje. */
    public static Konto kandydatNaKuriera(String email, String hasloHash, String imie, String strefa, Instant teraz) {
        Konto k = new Konto(email, hasloHash, imie, Rola.KURIER, teraz);
        k.status = StatusKonta.OCZEKUJE;
        k.strefaKuriera = strefa;
        return k;
    }

    /** US-B2B-01: konto firmowe (rola KLIENT + dane do faktury). Aktywne od razu. */
    public static Konto firmowe(String email, String hasloHash, String imie,
                                String nazwaFirmy, String nip, String adresFaktury, Instant teraz) {
        Konto k = new Konto(email, hasloHash, imie, Rola.KLIENT, teraz);
        k.zapiszDaneFirmy(nazwaFirmy, nip, adresFaktury);
        return k;
    }

    /** US-B2B-01: zapisuje lub aktualizuje dane firmy do faktury. */
    public void zapiszDaneFirmy(String nazwaFirmy, String nip, String adresFaktury) {
        this.nazwaFirmy = nazwaFirmy;
        this.nip = nip;
        this.adresFaktury = adresFaktury;
    }

    /** Zmiana imienia w ekranie profilu (/profil). */
    public void zmienImie(String noweImie) {
        this.imie = noweImie;
    }

    /** Zmiana hasła w ekranie profilu (/profil) — zawsze zapisujemy wyłącznie hash BCrypt. */
    public void zmienHasloHash(String nowyHash) {
        this.hasloHash = nowyHash;
    }

    public boolean isFirmowe() { return nazwaFirmy != null && !nazwaFirmy.isBlank(); }
    public String getNazwaFirmy() { return nazwaFirmy; }
    public String getNip() { return nip; }
    public String getAdresFaktury() { return adresFaktury; }

    /** Formatuje 10 cyfr NIP jako 583-000-11-22 dla czytelności na ekranie. */
    public String getNipSformatowany() {
        if (nip == null || nip.length() != 10) {
            return nip;
        }
        return nip.substring(0, 3) + "-" + nip.substring(3, 6) + "-" + nip.substring(6, 8) + "-" + nip.substring(8);
    }

    public boolean isAktywne() { return status == null || status == StatusKonta.AKTYWNE; }

    /** US-KUR-03 KA4, KA5. Akceptować i odrzucać można tylko zgłoszenie, które czeka. */
    public void akceptuj() { zmienZgloszenie(StatusKonta.AKTYWNE); }

    public void odrzuc() { zmienZgloszenie(StatusKonta.ODRZUCONE); }

    private void zmienZgloszenie(StatusKonta nowy) {
        if (status != StatusKonta.OCZEKUJE) {
            throw new IllegalStateException("To zgłoszenie zostało już rozpatrzone.");
        }
        status = nowy;
    }

    /** US-B2C-10 KA1: zapisuje adres, zastępując poprzedni (jeden adres na konto). */
    public void zapamietajAdres(String ulica, String kodPocztowy, String miasto, String uwagi) {
        this.adresUlica = ulica;
        this.adresKodPocztowy = kodPocztowy;
        this.adresMiasto = miasto;
        this.adresUwagi = uwagi;
    }

    /** US-B2C-10 KA6. */
    public void usunAdres() {
        zapamietajAdres(null, null, null, null);
    }

    public boolean maZapisanyAdres() { return adresUlica != null; }
    public String getAdresUlica() { return adresUlica; }
    public String getAdresKodPocztowy() { return adresKodPocztowy; }
    public String getAdresMiasto() { return adresMiasto; }
    public String getAdresUwagi() { return adresUwagi; }

    public StatusKonta getStatus() { return status == null ? StatusKonta.AKTYWNE : status; }
    public String getStrefaKuriera() { return strefaKuriera; }
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getHasloHash() { return hasloHash; }
    public String getImie() { return imie; }
    public Rola getRola() { return rola; }
    public Instant getZgodaPolitykaAt() { return zgodaPolitykaAt; }
    public Instant getUtworzonoAt() { return utworzonoAt; }

    /** Czas utworzenia w strefie Warszawy, do wyświetlenia (#temporals nie formatuje Instant). */
    public java.time.LocalDateTime getUtworzonoLokalnie() {
        return java.time.LocalDateTime.ofInstant(utworzonoAt, pl.kaucjarz.config.ZegarConfig.STREFA);
    }
}
