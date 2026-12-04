package pl.kaucjarz.rozliczenie;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;

/**
 * Saldo kuriera, czyli ile kurier ma oddać firmie (US-KUR-04 KA6), i rozliczenia z kurierami po stronie admina (US-ADM-04).
 */
@Service
@Transactional(readOnly = true)
public class RozliczeniaKurierowService {

    /** Wiersz historii: operacja i (dla paragonu) rozliczenie zlecenia ze szczegółami. */
    public record PozycjaKuriera(OperacjaKuriera operacja, Rozliczenie rozliczenie) { }

    private final OperacjaKurieraRepository operacje;
    private final RozliczenieRepository rozliczenia;
    private final KontoRepository konta;
    private final Clock clock;

    public RozliczeniaKurierowService(OperacjaKurieraRepository operacje, RozliczenieRepository rozliczenia,
                                      KontoRepository konta, Clock clock) {
        this.operacje = operacje;
        this.rozliczenia = rozliczenia;
        this.konta = konta;
        this.clock = clock;
    }

    /** US-KUR-04 KA6. */
    public long saldoGroszy(String emailKuriera) {
        return operacje.saldoGroszy(emailKuriera);
    }

    public List<PozycjaKuriera> historia(String emailKuriera) {
        return zRozliczeniami(operacje.findByKurierEmailOrderByKiedyDescIdDesc(emailKuriera));
    }

    /** US-ADM-04 KA3. */
    public List<DlugKuriera> dlugi() {
        return operacje.dlugi();
    }

    /** US-ADM-04 KA4: kurier (404, gdy nie ma albo to nie kurier). */
    public Konto kurier(Long id) {
        return konta.findById(id).filter(k -> k.getRola() == Rola.KURIER)
                .orElseThrow(() -> new IllegalArgumentException("Nie ma takiego kuriera"));
    }

    public long saldoGroszy(Long kurierId) {
        return operacje.saldoGroszy(kurierId);
    }

    public List<PozycjaKuriera> historia(Long kurierId) {
        return zRozliczeniami(operacje.findByKurierIdOrderByKiedyDescIdDesc(kurierId));
    }

    /** US-ADM-04 KA5, KA6: wpłata całej kwoty (symulacja). Zwraca kwotę wpłaty. */
    @Transactional
    public long oznaczWplate(Long kurierId) {
        Konto k = kurier(kurierId);
        long saldo = operacje.saldoGroszy(kurierId);
        if (saldo <= 0) {
            throw new IllegalStateException("Kurier " + k.getImie() + " nie ma nic do oddania.");
        }
        operacje.save(new OperacjaKuriera(k, OperacjaKuriera.Typ.WPLATA, -saldo, null, Instant.now(clock)));
        return saldo;
    }

    private List<PozycjaKuriera> zRozliczeniami(List<OperacjaKuriera> lista) {
        List<Long> idZlecen = lista.stream().filter(o -> o.getZlecenie() != null)
                .map(o -> o.getZlecenie().getId()).toList();
        Map<Long, Rozliczenie> wgZlecenia = rozliczenia.findByZlecenieIdIn(idZlecen).stream()
                .collect(Collectors.toMap(r -> r.getZlecenie().getId(), Function.identity()));
        return lista.stream()
                .map(o -> new PozycjaKuriera(o,
                        o.getZlecenie() == null ? null : wgZlecenia.get(o.getZlecenie().getId())))
                .toList();
    }
}
