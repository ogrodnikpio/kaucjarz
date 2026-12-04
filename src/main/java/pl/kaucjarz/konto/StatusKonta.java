package pl.kaucjarz.konto;

/**
 * Czy konto może się logować (US-KUR-03, Z-7).
 * Klienci i admin są od razu AKTYWNE. Kurier ze zgłoszenia czeka na akceptację admina.
 */
public enum StatusKonta {
    AKTYWNE("aktywne"),
    OCZEKUJE("czeka na akceptację"),
    ODRZUCONE("odrzucone");

    private final String etykieta;

    StatusKonta(String etykieta) {
        this.etykieta = etykieta;
    }

    public String getEtykieta() { return etykieta; }
}
