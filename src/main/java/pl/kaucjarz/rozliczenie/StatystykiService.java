package pl.kaucjarz.rozliczenie;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.konto.StatusKonta;
import pl.kaucjarz.zlecenie.StatusZlecenia;
import pl.kaucjarz.zlecenie.Zlecenie;
import pl.kaucjarz.zlecenie.ZlecenieRepository;

/**
 * Zbiorcze statystyki dla panelu admina (/admin/statystyki):
 * zlecenia wg statusu, finanse (w groszach, Z-8), opakowania, konta (B2C/B2B/kurierzy) oraz aktywność stref.
 */
@Service
public class StatystykiService {

    private final ZlecenieRepository zlecenia;
    private final RozliczenieRepository rozliczenia;
    private final KontoRepository konta;

    public StatystykiService(ZlecenieRepository zlecenia, RozliczenieRepository rozliczenia, KontoRepository konta) {
        this.zlecenia = zlecenia;
        this.rozliczenia = rozliczenia;
        this.konta = konta;
    }

    @Transactional(readOnly = true)
    public Podsumowanie podsumowanie() {
        return oblicz(zlecenia.wszystkieZeStrefaIKlientem(), rozliczenia.findAll(), konta.findAll());
    }

    /** Czysta funkcja agregująca — łatwa do testowania jednostkowego bez Springa i bazy. */
    public static Podsumowanie oblicz(List<Zlecenie> wszystkieZlecenia,
                                      List<Rozliczenie> wszystkieRozliczenia,
                                      List<Konto> wszystkieKonta) {
        Map<StatusZlecenia, Long> wgStatusu = new EnumMap<>(StatusZlecenia.class);
        for (StatusZlecenia s : StatusZlecenia.values()) {
            wgStatusu.put(s, 0L);
        }

        long zleceniaB2B = 0;
        Map<String, long[]> strefyLiczniki = new HashMap<>();   // [0] = wszystkie, [1] = rozliczone
        for (Zlecenie z : wszystkieZlecenia) {
            wgStatusu.merge(z.getStatus(), 1L, Long::sum);
            if (z.getKlient() != null && z.getKlient().isFirmowe()) {
                zleceniaB2B++;
            }
            if (z.getStrefa() != null) {
                long[] para = strefyLiczniki.computeIfAbsent(z.getStrefa().getNazwa(), k -> new long[2]);
                para[0]++;
                if (z.getStatus() == StatusZlecenia.ROZLICZONE) {
                    para[1]++;
                }
            }
        }

        List<StatystykaStrefy> strefy = strefyLiczniki.entrySet().stream()
                .map(e -> new StatystykaStrefy(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparingLong(StatystykaStrefy::liczbaZlecen).reversed()
                        .thenComparing(StatystykaStrefy::nazwa))
                .toList();

        long brutto = 0;
        long prowizja = 0;
        long netto = 0;
        long udzialKurierow = 0;
        int pet = 0;
        int puszki = 0;
        int szklo = 0;
        int odrzucone = 0;

        for (Rozliczenie r : wszystkieRozliczenia) {
            brutto += r.getBruttoGroszy();
            prowizja += r.getProwizjaGroszy();
            netto += r.getNettoGroszy();
            if (r.getUdzialKurieraGroszy() != null) {
                udzialKurierow += r.getUdzialKurieraGroszy();
            }
            Map<TypOpakowania, Integer> przyjete = r.getPrzyjete();
            pet += przyjete.getOrDefault(TypOpakowania.PET, 0);
            puszki += przyjete.getOrDefault(TypOpakowania.PUSZKA, 0);
            szklo += przyjete.getOrDefault(TypOpakowania.SZKLO, 0);
            odrzucone += r.getOdrzuconeRazem();
        }

        long klienciB2C = 0;
        long klienciB2B = 0;
        long kurierzyAktywni = 0;
        long kurierzyOczekujacy = 0;

        for (Konto k : wszystkieKonta) {
            if (k.getRola() == Rola.KLIENT) {
                if (k.isFirmowe()) {
                    klienciB2B++;
                } else {
                    klienciB2C++;
                }
            } else if (k.getRola() == Rola.KURIER) {
                if (k.isAktywne()) {
                    kurierzyAktywni++;
                } else if (k.getStatus() == StatusKonta.OCZEKUJE) {
                    kurierzyOczekujacy++;
                }
            }
        }

        return new Podsumowanie(
                wszystkieZlecenia.size(),
                zleceniaB2B,
                wgStatusu,
                brutto,
                prowizja,
                udzialKurierow,
                prowizja - udzialKurierow,
                netto,
                pet,
                puszki,
                szklo,
                pet + puszki + szklo,
                odrzucone,
                klienciB2C,
                klienciB2B,
                kurierzyAktywni,
                kurierzyOczekujacy,
                strefy
        );
    }

    public record StatystykaStrefy(String nazwa, long liczbaZlecen, long rozliczone) { }

    public record Podsumowanie(
            long zleceniaRazem,
            long zleceniaB2B,
            Map<StatusZlecenia, Long> zleceniaWgStatusu,
            long bruttoGroszy,
            long prowizjaGroszy,
            long udzialKurierowGroszy,
            long zyskFirmyGroszy,
            long nettoKlientowGroszy,
            int przyjetePet,
            int przyjetePuszki,
            int przyjeteSzklo,
            int przyjeteRazem,
            int odrzuconeRazem,
            long klienciB2C,
            long klienciB2B,
            long kurierzyAktywni,
            long kurierzyOczekujacy,
            List<StatystykaStrefy> strefy
    ) { }
}
