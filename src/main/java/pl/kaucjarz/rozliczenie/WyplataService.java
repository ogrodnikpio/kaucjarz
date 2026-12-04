package pl.kaucjarz.rozliczenie;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;

/**
 * Wypłata salda (symulacja) i darowizna na fundację (US-B2C-06).
 * Bez prawdziwych płatności: wypłata to tylko operacja ze statusem „Zlecona (symulacja)”.
 * Upraszczamy: zawsze przekazujemy całe saldo naraz (uwagi do US-B2C-06).
 */
@Service
public class WyplataService {

    /** Minimalne saldo do wypłaty: 10,00 zł (KA1, KA2). Darowizna nie ma minimum (KA3). */
    public static final long MINIMUM_WYPLATY_GROSZY = 1000;

    public static final String STATUS_SYMULACJA = "Zlecona (symulacja)";

    private final OperacjaSaldaRepository operacje;
    private final FundacjaRepository fundacje;
    private final KontoRepository konta;
    private final Clock clock;

    public WyplataService(OperacjaSaldaRepository operacje, FundacjaRepository fundacje,
                          KontoRepository konta, Clock clock) {
        this.operacje = operacje;
        this.fundacje = fundacje;
        this.konta = konta;
        this.clock = clock;
    }

    /**
     * Numer rachunku po oczyszczeniu: bez spacji i bez prefiksu PL; pusto, gdy to nie 26 cyfr (KA1).
     * Sprawdzamy tylko format, nie sumę kontrolną, żeby na prezentacji dało się wpisać dowolny fikcyjny numer.
     */
    public static Optional<String> oczyscRachunek(String wpisany) {
        if (wpisany == null) {
            return Optional.empty();
        }
        String r = wpisany.replaceAll("[\\s-]", "").toUpperCase();
        if (r.startsWith("PL")) {
            r = r.substring(2);
        }
        return r.matches("\\d{26}") ? Optional.of(r) : Optional.empty();
    }

    /** KA1. Zwraca wypłaconą kwotę w groszach. */
    @Transactional
    public long wyplac(String email, String rachunek) {
        String nr = oczyscRachunek(rachunek)
                .orElseThrow(() -> new IllegalArgumentException("Numer rachunku musi mieć 26 cyfr"));
        long saldo = operacje.saldoGroszy(email);
        if (saldo < MINIMUM_WYPLATY_GROSZY) {
            throw new IllegalStateException("Wypłata możliwa od 10,00 zł salda");
        }
        operacje.save(new OperacjaSalda(klient(email), OperacjaSalda.Typ.WYPLATA, -saldo, null,
                Instant.now(clock), "rachunek •••• " + nr.substring(22), STATUS_SYMULACJA));
        return saldo;
    }

    /** KA3. Zwraca przekazaną kwotę w groszach. */
    @Transactional
    public long przekazFundacji(String email, Long fundacjaId) {
        Fundacja f = fundacje.findById(fundacjaId == null ? -1L : fundacjaId)
                .orElseThrow(() -> new IllegalArgumentException("Wybierz fundację z listy"));
        long saldo = operacje.saldoGroszy(email);
        if (saldo <= 0) {
            throw new IllegalStateException("Saldo jest puste, nie ma czego przekazać");
        }
        operacje.save(new OperacjaSalda(klient(email), OperacjaSalda.Typ.DAROWIZNA, -saldo, null,
                Instant.now(clock), f.getNazwa(), null));
        return saldo;
    }

    private Konto klient(String email) {
        return konta.findByEmail(email).orElseThrow();
    }
}
