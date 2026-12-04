package pl.kaucjarz.rozliczenie;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saldo i historia klienta (US-B2C-05). Saldo zawsze liczymy z operacji, nie trzymamy go w osobnym polu. */
@Service
@Transactional(readOnly = true)
public class SaldoService {

    /** Wiersz historii: operacja i (dla wpływu) jej rozliczenie ze szczegółami. */
    public record PozycjaHistorii(OperacjaSalda operacja, Rozliczenie rozliczenie) { }

    private final OperacjaSaldaRepository operacje;
    private final RozliczenieRepository rozliczenia;

    public SaldoService(OperacjaSaldaRepository operacje, RozliczenieRepository rozliczenia) {
        this.operacje = operacje;
        this.rozliczenia = rozliczenia;
    }

    /** KA1, KA5: tylko zatwierdzone rozliczenia (i późniejsze wypłaty) wpływają na saldo. */
    public long saldoGroszy(String email) {
        return operacje.saldoGroszy(email);
    }

    /** KA2: od najnowszych; rozliczenia dociągnięte jednym zapytaniem. */
    public List<PozycjaHistorii> historia(String email) {
        List<OperacjaSalda> lista = operacje.findByKlientEmailOrderByKiedyDescIdDesc(email);
        List<Long> idZlecen = lista.stream().filter(o -> o.getZlecenie() != null)
                .map(o -> o.getZlecenie().getId()).toList();
        Map<Long, Rozliczenie> wgZlecenia = rozliczenia.findByZlecenieIdIn(idZlecen).stream()
                .collect(Collectors.toMap(r -> r.getZlecenie().getId(), Function.identity()));
        return lista.stream()
                .map(o -> new PozycjaHistorii(o,
                        o.getZlecenie() == null ? null : wgZlecenia.get(o.getZlecenie().getId())))
                .toList();
    }
}
