package pl.kaucjarz.rozliczenie;

import java.time.Clock;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Zmiana cennika przez admina (US-ADM-03 KA1, KA2, KA6).
 * Każdy zapis to NOWA wersja cennika; stare rozliczenia mają stawkę skopiowaną, więc się nie zmieniają.
 */
@Service
public class CennikService {

    /** Najwyższa stała opłata, jaką przyjmujemy z formularza: 10,00 zł (zabezpieczenie przed literówką). */
    public static final int MAKS_STALA_GROSZY = 1000;

    /** KA6: kaucja najtańszego opakowania (PET i puszka = 0,50 zł). */
    public static final int PROG_OSTRZEZENIA_GROSZY = TypOpakowania.PET.getKaucjaGroszy();

    private static final Pattern KWOTA = Pattern.compile("(\\d{1,2})(?:[,.](\\d{1,2}))?");

    /** Domyślna stawka kuriera w punkcie zwrotu (US-ADM-04 KA1): 0,05 zł za sztukę. */
    public static final int DOMYSLNA_STAWKA_KURIERA_GROSZY = 5;

    private final CennikRepository cenniki;
    private final StawkaKurieraRepository stawkiKuriera;
    private final PrzeliczenieService przeliczenie;
    private final Clock clock;

    public CennikService(CennikRepository cenniki, StawkaKurieraRepository stawkiKuriera,
                         PrzeliczenieService przeliczenie, Clock clock) {
        this.cenniki = cenniki;
        this.stawkiKuriera = stawkiKuriera;
        this.przeliczenie = przeliczenie;
        this.clock = clock;
    }

    /** Aktualna stawka kuriera w groszach za sztukę (najnowsza wersja albo domyślna). */
    @Transactional(readOnly = true)
    public int stawkaKuriera() {
        return stawkiKuriera.findFirstByOrderByObowiazujeOdDescIdDesc()
                .map(StawkaKuriera::getGroszyZaSztuke).orElse(DOMYSLNA_STAWKA_KURIERA_GROSZY);
    }

    /** US-ADM-04 KA2: firma dopłaca, gdy kurier dostaje za sztukę więcej niż stała prowizja. */
    public static boolean ostrzezenieKuriera(Cennik c, int stawkaKuriera) {
        return c.getModel() == ModelProwizji.STALA_ZA_SZTUKE && stawkaKuriera > c.getStawka();
    }

    /** US-ADM-04 KA1: nowa wersja stawki kuriera, 0,00–10,00 zł. */
    @Transactional
    public StawkaKuriera zmienStawkeKuriera(String wartosc) {
        int grosze = zlNaGrosze(wartosc);
        if (grosze > MAKS_STALA_GROSZY) {
            throw new IllegalArgumentException("Stawka kuriera może wynosić od 0,00 do 10,00 zł.");
        }
        return stawkiKuriera.save(new StawkaKuriera(grosze, Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public Cennik aktualny() {
        return przeliczenie.aktualnyCennik();
    }

    /** KA6: czy pokazać ostrzeżenie dla danego cennika. */
    public static boolean ostrzezenie(ModelProwizji model, int stawka) {
        return model == ModelProwizji.STALA_ZA_SZTUKE && stawka > PROG_OSTRZEZENIA_GROSZY;
    }

    /** "0,10" / "0.1" / "1" -> grosze. Pusto lub zły format -> wyjątek. */
    static int zlNaGrosze(String tekst) {
        Matcher m = KWOTA.matcher(tekst == null ? "" : tekst.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Podaj kwotę w złotych, np. 0,10.");
        }
        int zl = Integer.parseInt(m.group(1));
        String gr = m.group(2) == null ? "0" : m.group(2);
        int grosze = gr.length() == 1 ? Integer.parseInt(gr) * 10 : Integer.parseInt(gr);
        return zl * 100 + grosze;
    }

    /** KA1: zapis nowej wersji. Zwraca zapisany cennik. */
    @Transactional
    public Cennik zmien(ModelProwizji model, String wartosc) {
        if (model == null) {
            throw new IllegalArgumentException("Wybierz model prowizji.");
        }
        int stawka;
        if (model == ModelProwizji.STALA_ZA_SZTUKE) {
            stawka = zlNaGrosze(wartosc);
            if (stawka > MAKS_STALA_GROSZY) {
                throw new IllegalArgumentException("Stała opłata może wynosić od 0,00 do 10,00 zł.");
            }
        } else {
            try {
                stawka = Integer.parseInt(wartosc == null ? "" : wartosc.trim().replace("%", ""));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Podaj procent jako liczbę całkowitą 0–100.");
            }
            if (stawka < 0 || stawka > 100) {
                throw new IllegalArgumentException("Podaj procent jako liczbę całkowitą 0–100.");
            }
        }
        return cenniki.save(new Cennik(model, stawka, Instant.now(clock)));
    }
}
