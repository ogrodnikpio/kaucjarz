package pl.kaucjarz.rozliczenie;

/** Jak liczymy prowizję [Z-2]. Domyślnie stała kwota za przyjętą sztukę; procent to opcja z US-ADM-03. */
public enum ModelProwizji {
    STALA_ZA_SZTUKE("Stała opłata za sztukę"),
    PROCENT_OD_KAUCJI("Procent od kaucji");

    private final String etykieta;

    ModelProwizji(String etykieta) {
        this.etykieta = etykieta;
    }

    public String getEtykieta() { return etykieta; }
}
