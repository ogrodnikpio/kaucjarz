package pl.kaucjarz.rozliczenie;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.powiadomienie.PowiadomienieService;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Worek;
import pl.kaucjarz.zlecenie.WorekRepository;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/** Przeliczenie worków w hubie i zatwierdzenie rozliczenia (US-ADM-02). */
@Service
public class PrzeliczenieService {

    /** Domyślny cennik [Z-2]: 0,10 zł za przyjętą sztukę. Używany, gdy w bazie nie ma żadnego. */
    public static final int DOMYSLNA_STAWKA_GROSZY = 10;

    private final WorekRepository worki;
    private final ZlecenieRepository zlecenia;
    private final CennikRepository cenniki;
    private final RozliczenieRepository rozliczenia;
    private final OperacjaSaldaRepository operacje;
    private final PowiadomienieService powiadomienia;
    private final Kwoty kwoty;
    private final Clock clock;

    public PrzeliczenieService(WorekRepository worki, ZlecenieRepository zlecenia, CennikRepository cenniki,
                               RozliczenieRepository rozliczenia, OperacjaSaldaRepository operacje,
                               PowiadomienieService powiadomienia, Kwoty kwoty, Clock clock) {
        this.worki = worki;
        this.zlecenia = zlecenia;
        this.cenniki = cenniki;
        this.rozliczenia = rozliczenia;
        this.operacje = operacje;
        this.powiadomienia = powiadomienia;
        this.kwoty = kwoty;
        this.clock = clock;
    }

    public Cennik aktualnyCennik() {
        return cenniki.findFirstByOrderByObowiazujeOdDescIdDesc()
                .orElseGet(() -> new Cennik(ModelProwizji.STALA_ZA_SZTUKE, DOMYSLNA_STAWKA_GROSZY, Instant.EPOCH));
    }

    /**
     * Czy wynik worka można jeszcze zapisać/poprawić (KA5: po rozliczeniu nie).
     * Zlecenia wiezione do punktu zwrotu rozlicza kurier, nie hub (US-KUR-04 KA2).
     */
    public static boolean moznaPrzeliczac(Zlecenie z) {
        return !z.isDoPunktuZwrotu()
                && (z.getStatus() == StatusZlecenia.ODEBRANE || z.getStatus() == StatusZlecenia.PRZELICZONE);
    }

    /** KA2, KA3, KA5. */
    @Transactional
    public Worek zapiszWynik(String kod, FormularzPrzeliczenia f) {
        Worek w = worki.findByKod(kod).orElseThrow(() -> new IllegalArgumentException("Nie ma worka " + kod));
        Zlecenie z = w.getZlecenie();
        if (!w.isOdebrany()) {   // Z-6: worek, którego kurier nie zabrał, nie trafia do huba
            throw new IllegalStateException("Worek " + kod + " nie został odebrany przez kuriera.");
        }
        if (z.isDoPunktuZwrotu()) {   // US-KUR-04 KA2
            throw new IllegalStateException("Worki zlecenia " + z.getNumer()
                    + " rozlicza kurier w punkcie zwrotu, nie hub.");
        }
        if (!moznaPrzeliczac(z)) {
            throw new IllegalStateException("Zlecenie " + z.getNumer() + " ma status „"
                    + z.getStatus().getEtykieta() + "”, wyniku nie można zmienić.");
        }
        Instant teraz = Instant.now(clock);
        w.zapiszWynik(f.getPet(), f.getPuszki(), f.getSzklo(), f.getBezZnaku(), f.getZgniecione(),
                f.getNieczytelnyKod(), teraz);
        // KA3: gdy wszystkie odebrane worki mają wynik -> PRZELICZONE
        if (worki.findByZlecenieIdAndOdebranyTrueOrderByKod(z.getId()).stream().allMatch(Worek::isPrzeliczony)) {
            z.oznaczPrzeliczone(teraz);
        }
        return w;
    }

    /** Podsumowanie według aktualnego cennika (KA3), liczone na bieżąco, więc poprawki je zmieniają (KA5). */
    public Wynik podsumowanie(Long zlecenieId) {
        return policz(worki.findByZlecenieIdAndOdebranyTrueOrderByKod(zlecenieId), aktualnyCennik());
    }

    /** KA4: zatwierdzenie. Zapisuje rozliczenie ze stawką i operację na saldzie klienta. */
    @Transactional
    public Rozliczenie zatwierdz(Long zlecenieId) {
        Zlecenie z = zlecenia.findById(zlecenieId)
                .orElseThrow(() -> new IllegalArgumentException("Nie ma takiego zlecenia"));
        List<Worek> lista = worki.findByZlecenieIdAndOdebranyTrueOrderByKod(zlecenieId);
        Cennik cennik = aktualnyCennik();
        Wynik wynik = policz(lista, cennik);
        Instant teraz = Instant.now(clock);
        z.oznaczRozliczone(teraz);   // rzuci wyjątek, jeśli status nie jest PRZELICZONE
        Rozliczenie r = rozliczenia.save(new Rozliczenie(z, wynik, odrzuconePerPowod(lista), cennik, teraz));
        operacje.save(new OperacjaSalda(z.getKlient(), OperacjaSalda.Typ.WPLYW_Z_ROZLICZENIA,
                wynik.nettoGroszy(), z, teraz));
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Zlecenie " + z.getNumer() + " zostało rozliczone! Wpływ na saldo: " + kwoty.zl(wynik.nettoGroszy()) + ".",
                "/klient/historia");
        return r;
    }

    public Optional<Rozliczenie> rozliczenie(Long zlecenieId) {
        return rozliczenia.findByZlecenieId(zlecenieId);
    }

    private static Wynik policz(List<Worek> lista, Cennik cennik) {
        int pet = 0, puszki = 0, szklo = 0;
        for (Worek w : lista) {
            if (w.isPrzeliczony()) {
                pet += w.getPrzyjetePet();
                puszki += w.getPrzyjetePuszki();
                szklo += w.getPrzyjeteSzklo();
            }
        }
        int[] odrz = odrzuconePerPowod(lista);
        return Kalkulator.policz(
                Map.of(TypOpakowania.PET, pet, TypOpakowania.PUSZKA, puszki, TypOpakowania.SZKLO, szklo),
                odrz[0] + odrz[1] + odrz[2], cennik.getModel(), cennik.getStawka());
    }

    /** [bez znaku, zgniecione, nieczytelny kod] zsumowane po workach. */
    private static int[] odrzuconePerPowod(List<Worek> lista) {
        int[] r = new int[3];
        for (Worek w : lista) {
            if (w.isPrzeliczony()) {
                r[0] += w.getOdrzuconeBezZnaku();
                r[1] += w.getOdrzuconeZgniecione();
                r[2] += w.getOdrzuconeNieczytelnyKod();
            }
        }
        return r;
    }
}
