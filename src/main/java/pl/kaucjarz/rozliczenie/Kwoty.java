package pl.kaucjarz.rozliczenie;

import org.springframework.stereotype.Component;

/**
 * Formatowanie groszy do wyświetlenia. W szablonie: ${@kwoty.zl(2850)} -> "28,50 zł".
 * (@kwoty to nazwa tego beana Springa.)
 */
@Component("kwoty")
public class Kwoty {

    public String zl(long grosze) {
        String znak = grosze < 0 ? "−" : "";
        long abs = Math.abs(grosze);
        return znak + (abs / 100) + "," + String.format("%02d", abs % 100) + " zł";
    }

    /** Opis stawki, np. "0,10 zł/szt." albo "15%". */
    public String stawka(ModelProwizji model, int stawka) {
        return model == ModelProwizji.STALA_ZA_SZTUKE ? zl(stawka) + "/szt." : stawka + "%";
    }
}
