package pl.kaucjarz.zlecenie;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.strefa.Strefa;

/**
 * Zlecenie odbioru worków (US-B2C-02). Tabela ZLECENIE.
 * Status zmieniamy tylko metodami tej klasy, żeby każda zmiana trafiła do historii (US-B2C-04 KA2).
 */
@Entity
@Table(name = "zlecenie")
public class Zlecenie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "klient_id")
    private Konto klient;

    /** Strefa, w której był kod w chwili zamówienia. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "strefa_id")
    private Strefa strefa;

    @Column(nullable = false, length = 120)
    private String ulica;

    @Column(name = "kod_pocztowy", nullable = false, length = 6)
    private String kodPocztowy;

    @Column(nullable = false, length = 60)
    private String miasto;

    @Column(name = "uwagi_dla_kuriera", length = 300)
    private String uwagiDlaKuriera;

    @Column(name = "data_odbioru", nullable = false)
    private LocalDate dataOdbioru;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OknoOdbioru okno;

    @Column(name = "liczba_workow", nullable = false)
    private int liczbaWorkow;

    /** Tylko informacyjnie; o kwocie decyduje przeliczenie w hubie [Z-1]. */
    @Column(name = "szacowana_liczba_opakowan")
    private Integer szacowanaLiczbaOpakowan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusZlecenia status;

    @Column(name = "zamowiono_at", nullable = false)
    private Instant zamowionoAt;

    /** Kurier, który ma odebrać worki (US-ADM-01, US-KUR-05). Pusty, dopóki admin nie przypisze albo kurier nie weźmie. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kurier_id")
    private Konto kurier;

    /** Ile worków kurier faktycznie odebrał (US-KUR-02 KA1); może różnić się od zamówionej liczby (KA3). */
    @Column(name = "liczba_odebranych_workow")
    private Integer liczbaOdebranychWorkow;

    /** Notatka kuriera, np. dlaczego odebrano inną liczbę worków (KA3). */
    @Column(name = "notatka_kuriera", length = 200)
    private String notatkaKuriera;

    /**
     * Dokąd kurier wiezie worki (Z-10, US-KUR-04 KA1). Puste w zleceniach sprzed tej zmiany i przed odbiorem;
     * getter traktuje puste jak HUB. EnumType.STRING: w bazie zapisuje się nazwa, np. PUNKT_ZWROTU.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "cel_dostawy", length = 20)
    private CelDostawy celDostawy;

    /** Powód podany przez kuriera przy nieudanym odbiorze (US-B2C-04 KA5, ustawi go US-KUR-02). */
    @Column(name = "powod_nieodebrania", length = 200)
    private String powodNieodebrania;

    /** Historia statusów od najstarszej. cascade = ALL: zapis zlecenia zapisuje też historię. */
    @OneToMany(mappedBy = "zlecenie", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("kiedy ASC, id ASC")
    private List<ZmianaStatusu> historia = new ArrayList<>();

    protected Zlecenie() {
        // wymagany przez JPA
    }

    public Zlecenie(Konto klient, Strefa strefa, String ulica, String kodPocztowy, String miasto,
                    String uwagiDlaKuriera, LocalDate dataOdbioru, OknoOdbioru okno,
                    int liczbaWorkow, Integer szacowanaLiczbaOpakowan, Instant teraz) {
        this.klient = klient;
        this.strefa = strefa;
        this.ulica = ulica;
        this.kodPocztowy = kodPocztowy;
        this.miasto = miasto;
        this.uwagiDlaKuriera = uwagiDlaKuriera;
        this.dataOdbioru = dataOdbioru;
        this.okno = okno;
        this.liczbaWorkow = liczbaWorkow;
        this.szacowanaLiczbaOpakowan = szacowanaLiczbaOpakowan;
        this.zamowionoAt = teraz;
        zmienStatus(StatusZlecenia.ZAMOWIONE, teraz);
    }

    /** Jedyne miejsce, które zmienia status: od razu dopisuje wpis do historii. */
    void zmienStatus(StatusZlecenia nowy, Instant kiedy) {
        this.status = nowy;
        this.historia.add(new ZmianaStatusu(this, nowy, kiedy));
    }

    /** US-B2C-08 KA1. Sprawdzenie, czy wolno, robi AnulowanieService. */
    void anuluj(Instant kiedy) {
        zmienStatus(StatusZlecenia.ANULOWANE, kiedy);
    }

    /**
     * US-ADM-01 KA2 i KA3: przypisanie kuriera albo zmiana kuriera.
     * ZAMOWIONE -> PRZYPISANE (wpis w historii); PRZYPISANE zostaje PRZYPISANE, zmienia się tylko kurier.
     */
    void przypiszKuriera(Konto kurier, Instant teraz) {
        if (status == StatusZlecenia.ZAMOWIONE) {
            this.kurier = kurier;
            zmienStatus(StatusZlecenia.PRZYPISANE, teraz);
        } else if (status == StatusZlecenia.PRZYPISANE) {
            this.kurier = kurier;
        } else {
            // KA5 (ODEBRANE i dalej), ANULOWANE; NIEODEBRANE ma osobną metodę z nowym terminem
            throw new IllegalStateException("Nie można przypisać kuriera w statusie " + status);
        }
    }

    /**
     * US-KUR-05 KA7: kurier rezygnuje, PRZYPISANE -> ZAMOWIONE bez kuriera (zlecenie wraca na listę wolnych).
     * Termin (20:00 dnia przed odbiorem) sprawdza WolneZleceniaService.
     */
    void zwolnijKuriera(Instant teraz) {
        if (status != StatusZlecenia.PRZYPISANE) {
            throw new IllegalStateException("Zrezygnować można tylko ze zlecenia PRZYPISANE, a jest " + status);
        }
        this.kurier = null;
        zmienStatus(StatusZlecenia.ZAMOWIONE, teraz);
    }

    /** Czy zlecenie czeka na kuriera (US-KUR-05 KA1). */
    public boolean isWolne() {
        return status == StatusZlecenia.ZAMOWIONE && kurier == null;
    }

    /** US-ADM-01 KA4: NIEODEBRANE -> PRZYPISANE z nowym terminem; powód nieodebrania zostaje w historii. */
    void przypiszPonownie(Konto kurier, LocalDate nowaData, OknoOdbioru noweOkno, Instant teraz) {
        if (status != StatusZlecenia.NIEODEBRANE) {
            throw new IllegalStateException("Ponowne przypisanie tylko dla NIEODEBRANE, a jest " + status);
        }
        this.kurier = kurier;
        this.dataOdbioru = nowaData;
        this.okno = noweOkno;
        zmienStatus(StatusZlecenia.PRZYPISANE, teraz);
    }

    /** US-KUR-02 KA1: PRZYPISANE -> ODEBRANE z wybranym celem (US-KUR-04 KA1). Worki zapisuje OdbiorService. */
    void potwierdzOdbior(int liczbaOdebranych, String notatka, CelDostawy cel, Instant teraz) {
        if (status != StatusZlecenia.PRZYPISANE) {
            throw new IllegalStateException("Odbiór można potwierdzić tylko w statusie PRZYPISANE, a jest " + status);
        }
        this.liczbaOdebranychWorkow = liczbaOdebranych;
        this.notatkaKuriera = notatka;
        this.celDostawy = cel == null ? CelDostawy.HUB : cel;
        zmienStatus(StatusZlecenia.ODEBRANE, teraz);
    }

    /** Czy kurier sam rozlicza to zlecenie w punkcie zwrotu (Z-10). */
    public boolean isDoPunktuZwrotu() {
        return celDostawy == CelDostawy.PUNKT_ZWROTU;
    }

    /** Czy kurier może teraz rozliczyć paragon (US-KUR-04 KA3, KA7). */
    public boolean czekaNaParagon() {
        return status == StatusZlecenia.ODEBRANE && isDoPunktuZwrotu();
    }

    /**
     * US-KUR-04 KA4: ODEBRANE -> ROZLICZONE bez kroku PRZELICZONE (liczył automat w punkcie zwrotu).
     * Rozliczenie, saldo klienta i saldo kuriera zapisuje PunktZwrotuService.
     */
    public void oznaczRozliczoneWPunkcie(Instant teraz) {
        if (!czekaNaParagon()) {
            throw new IllegalStateException("Paragon można rozliczyć tylko dla zlecenia odebranego do punktu zwrotu.");
        }
        zmienStatus(StatusZlecenia.ROZLICZONE, teraz);
    }

    /** US-KUR-02 KA5: PRZYPISANE -> NIEODEBRANE z powodem. Kurier zostaje zapisany do czasu ponownego przypisania. */
    void oznaczNieodebrane(String powod, Instant teraz) {
        if (status != StatusZlecenia.PRZYPISANE) {
            throw new IllegalStateException("Nieodebrane można oznaczyć tylko w statusie PRZYPISANE, a jest " + status);
        }
        this.powodNieodebrania = powod;
        zmienStatus(StatusZlecenia.NIEODEBRANE, teraz);
    }

    /** US-ADM-02 KA3: wszystkie worki przeliczone -> PRZELICZONE (raz; kolejne poprawki nie dublują kroku). */
    public void oznaczPrzeliczone(Instant teraz) {
        if (status == StatusZlecenia.ODEBRANE) {
            zmienStatus(StatusZlecenia.PRZELICZONE, teraz);
        } else if (status != StatusZlecenia.PRZELICZONE) {
            throw new IllegalStateException("Przeliczać można tylko zlecenia ODEBRANE lub PRZELICZONE, a jest " + status);
        }
    }

    /** US-ADM-02 KA4: PRZELICZONE -> ROZLICZONE. Rozliczenie i operację salda tworzy PrzeliczenieService. */
    public void oznaczRozliczone(Instant teraz) {
        if (status != StatusZlecenia.PRZELICZONE) {
            throw new IllegalStateException("Zatwierdzić można tylko zlecenie PRZELICZONE, a jest " + status);
        }
        zmienStatus(StatusZlecenia.ROZLICZONE, teraz);
    }

    /** Ostatnia data, kiedy zlecenie weszło w dany status (pusto, jeśli nigdy). */
    public Optional<Instant> kiedyStatus(StatusZlecenia s) {
        Optional<Instant> zHistorii = historia.stream().filter(z -> z.getStatus() == s)
                .map(ZmianaStatusu::getKiedy).reduce((a, b) -> b);
        // zlecenia złożone przed dodaniem historii (krok 2) mają tylko datę zamówienia
        // ZAMOWIONE to zawsze chwila zamówienia; po rezygnacji kuriera (US-KUR-05 KA7) status wraca
        // do ZAMOWIONE, ale klient dalej widzi pierwotną datę zamówienia. Dotyczy też zleceń sprzed historii (krok 2).
        if (s == StatusZlecenia.ZAMOWIONE) {
            return Optional.of(zamowionoAt);
        }
        return zHistorii;
    }

    /** Numer pokazywany klientowi, np. ZL-000042 (z numeru w bazie). */
    public String getNumer() {
        return id == null ? null : String.format("ZL-%06d", id);
    }

    public Long getId() { return id; }
    public Konto getKlient() { return klient; }
    public Strefa getStrefa() { return strefa; }
    public String getUlica() { return ulica; }
    public String getKodPocztowy() { return kodPocztowy; }
    public String getMiasto() { return miasto; }
    public String getUwagiDlaKuriera() { return uwagiDlaKuriera; }
    public LocalDate getDataOdbioru() { return dataOdbioru; }
    public OknoOdbioru getOkno() { return okno; }
    public int getLiczbaWorkow() { return liczbaWorkow; }
    public Integer getSzacowanaLiczbaOpakowan() { return szacowanaLiczbaOpakowan; }
    public StatusZlecenia getStatus() { return status; }
    public Instant getZamowionoAt() { return zamowionoAt; }
    public String getPowodNieodebrania() { return powodNieodebrania; }
    public Konto getKurier() { return kurier; }
    public Integer getLiczbaOdebranychWorkow() { return liczbaOdebranychWorkow; }
    public String getNotatkaKuriera() { return notatkaKuriera; }
    public List<ZmianaStatusu> getHistoria() { return historia; }
    public CelDostawy getCelDostawy() { return celDostawy == null ? CelDostawy.HUB : celDostawy; }

    /** Tylko dla testów i seeda: ustawia kuriera bez sprawdzania statusu. */
    public void przypiszKurieraDemo(Konto kurier) {
        this.kurier = kurier;
    }

    /** Tylko dla testów i seeda: odbiór z wybranym celem bez formularza (US-KUR-04). */
    public void odebranoDemo(CelDostawy cel, Instant kiedy) {
        potwierdzOdbior(liczbaWorkow, null, cel, kiedy);
    }

    /** Tylko dla testów i seeda: symuluje kroki, których ekrany jeszcze nie istnieją. */
    public void ustawStatusDemo(StatusZlecenia nowy, Instant kiedy, String powodNieodebrania) {
        zmienStatus(nowy, kiedy);
        this.powodNieodebrania = powodNieodebrania;
    }
}
