package pl.kaucjarz.rozliczenie;

/**
 * Typy opakowań w systemie kaucyjnym i ich kaucja w groszach (sekcja 3 wymagań).
 * Kwoty wynikają z prawa, dlatego są stałymi w kodzie, a nie w cenniku admina (US-ADM-03, uwagi).
 */
public enum TypOpakowania {
    PET("Butelka plastikowa do 3 l", 50),
    PUSZKA("Puszka do 1 l", 50),
    SZKLO("Szkło wielorazowe do 1,5 l", 100);

    private final String etykieta;
    private final int kaucjaGroszy;

    TypOpakowania(String etykieta, int kaucjaGroszy) {
        this.etykieta = etykieta;
        this.kaucjaGroszy = kaucjaGroszy;
    }

    public String getEtykieta() { return etykieta; }
    public int getKaucjaGroszy() { return kaucjaGroszy; }
}
