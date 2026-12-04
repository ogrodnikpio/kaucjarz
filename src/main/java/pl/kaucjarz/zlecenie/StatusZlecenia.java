package pl.kaucjarz.zlecenie;

/**
 * Cykl życia zlecenia (sekcja 5.0 wymagań).
 * ZAMOWIONE -> PRZYPISANE -> ODEBRANE -> PRZELICZONE -> ROZLICZONE,
 * plus NIEODEBRANE i ANULOWANE. Na razie powstają tylko zlecenia ZAMOWIONE (US-B2C-02).
 */
public enum StatusZlecenia {
    ZAMOWIONE("Zamówione"),
    PRZYPISANE("Przypisane do kuriera"),
    NIEODEBRANE("Nieodebrane"),
    ODEBRANE("Odebrane"),
    PRZELICZONE("Przeliczone"),
    ROZLICZONE("Rozliczone"),
    ANULOWANE("Anulowane");

    private final String etykieta;

    StatusZlecenia(String etykieta) {
        this.etykieta = etykieta;
    }

    /** Nazwa do pokazania klientowi (w bazie zapisujemy nazwę stałej, np. ZAMOWIONE). */
    public String getEtykieta() { return etykieta; }

    /** Główna ścieżka na osi statusów w szczegółach zlecenia (US-B2C-04 KA2). */
    public static final java.util.List<StatusZlecenia> OS = java.util.List.of(
            ZAMOWIONE, PRZYPISANE, ODEBRANE, PRZELICZONE, ROZLICZONE);

    /** Czy klient może jeszcze anulować w tym statusie (US-B2C-08 KA1, KA4). Termin sprawdza AnulowanieService. */
    public boolean pozwalaNaAnulowanie() {
        return this == ZAMOWIONE || this == PRZYPISANE;
    }

    /** Kurier już był: odebrał albo nie udało się odebrać (US-KUR-01 KA3). */
    public boolean zakonczonyDlaKuriera() {
        return this == ODEBRANE || this == NIEODEBRANE || this == PRZELICZONE || this == ROZLICZONE;
    }

    /** Pozycja na osi; NIEODEBRANE liczymy jak PRZYPISANE (kurier był, ale nie odebrał). */
    public int krokNaOsi() {
        return this == NIEODEBRANE ? OS.indexOf(PRZYPISANE) : OS.indexOf(this);
    }
}
