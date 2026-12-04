package pl.kaucjarz.zlecenie;

import java.util.ArrayList;
import java.util.List;

/**
 * Formularz „Potwierdź odbiór” (US-KUR-02 KA1–KA4).
 * Jeden wiersz na każdy worek zlecenia (kody nadała aplikacja przy zamówieniu [Z-6]).
 * Kurier zaznacza, które worki zabiera, i może dopisać notatkę dla huba. Kodów nie wpisuje.
 */
public class FormularzOdbioru {

    /** Jeden worek: id z bazy (ukryte pole), kod do wyświetlenia, zaznaczenie i notatka. */
    public static class WierszWorka {
        private Long id;
        private String kod;
        private boolean odebrany;
        private String notatka;

        public WierszWorka() {
        }

        public WierszWorka(Long id, String kod) {
            this.id = id;
            this.kod = kod;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getKod() { return kod; }
        public void setKod(String kod) { this.kod = kod; }
        public boolean isOdebrany() { return odebrany; }
        public void setOdebrany(boolean odebrany) { this.odebrany = odebrany; }
        public String getNotatka() { return notatka; }
        public void setNotatka(String notatka) { this.notatka = notatka == null ? null : notatka.trim(); }
    }

    private List<WierszWorka> worki = new ArrayList<>();
    /** Wymagana, gdy kurier zabiera mniej worków, niż zamówiono (KA3). */
    private String notatka;
    /** Dokąd kurier wiezie worki (US-KUR-04 KA1); domyślnie hub. */
    private CelDostawy cel = CelDostawy.HUB;

    /** Pusty formularz z wierszami dla worków zlecenia (nic niezaznaczone). */
    public static FormularzOdbioru dla(List<Worek> workiZlecenia) {
        FormularzOdbioru f = new FormularzOdbioru();
        workiZlecenia.forEach(w -> f.worki.add(new WierszWorka(w.getId(), w.getKod())));
        return f;
    }

    public List<WierszWorka> getWorki() { return worki; }
    public void setWorki(List<WierszWorka> worki) { this.worki = worki; }
    public String getNotatka() { return notatka; }
    public void setNotatka(String notatka) { this.notatka = notatka == null ? null : notatka.trim(); }
    public CelDostawy getCel() { return cel; }
    public void setCel(CelDostawy cel) { this.cel = cel == null ? CelDostawy.HUB : cel; }
}
