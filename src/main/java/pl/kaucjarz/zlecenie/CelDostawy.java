package pl.kaucjarz.zlecenie;

/**
 * Dokąd kurier wiezie odebrane worki (Z-10, US-KUR-04 KA1). Kurier wybiera przy każdym odbiorze.
 * HUB: liczy operator (US-ADM-02). PUNKT_ZWROTU: liczy automat w sklepie, kurier rozlicza paragon.
 */
public enum CelDostawy {
    HUB("Do huba"),
    PUNKT_ZWROTU("Do punktu zwrotu");

    private final String etykieta;

    CelDostawy(String etykieta) { this.etykieta = etykieta; }

    public String getEtykieta() { return etykieta; }
}
