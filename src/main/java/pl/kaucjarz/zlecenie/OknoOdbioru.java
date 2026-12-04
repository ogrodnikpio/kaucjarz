package pl.kaucjarz.zlecenie;

import java.time.LocalTime;

/** Okna odbioru: 2-godzinne, od 8:00 do 20:00 [Z-5]. */
public enum OknoOdbioru {
    OKNO_08_10(8),
    OKNO_10_12(10),
    OKNO_12_14(12),
    OKNO_14_16(14),
    OKNO_16_18(16),
    OKNO_18_20(18);

    private final LocalTime od;
    private final LocalTime doGodziny;

    OknoOdbioru(int godzinaOd) {
        this.od = LocalTime.of(godzinaOd, 0);
        this.doGodziny = od.plusHours(2);
    }

    public LocalTime getOd() { return od; }
    public LocalTime getDo() { return doGodziny; }

    /** Tekst do wyświetlenia, np. "8:00–10:00". */
    public String getEtykieta() {
        return od.getHour() + ":00–" + doGodziny.getHour() + ":00";
    }
}
