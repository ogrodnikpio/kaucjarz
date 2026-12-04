package pl.kaucjarz.zlecenie;

/** Lista powodów, z której kurier wybiera przy nieudanym odbiorze (US-KUR-02 KA5). */
public enum PowodNieodebrania {
    BRAK_KLIENTA("Brak klienta pod adresem"),
    BRAK_DOSTEPU("Brak dostępu do budynku"),
    BRAK_WORKOW("Worków nie było w umówionym miejscu"),
    KLIENT_ODMOWIL("Klient zrezygnował przy odbiorze");

    private final String etykieta;

    PowodNieodebrania(String etykieta) {
        this.etykieta = etykieta;
    }

    public String getEtykieta() { return etykieta; }
}
