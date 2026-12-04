package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.powiadomienie.PowiadomienieService;

/**
 * Wolne zlecenia: kurier sam bierze zlecenie i może z niego zrezygnować (US-KUR-05, Z-11).
 * Przypisywanie przez admina (US-ADM-01) działa dalej, w PrzypisywanieService.
 */
@Service
public class WolneZleceniaService {

    /** Komunikat dla kuriera, który przegrał wyścig o zlecenie (KA4). */
    public static final String KTOS_BYL_SZYBSZY = "Ktoś był szybszy: to zlecenie ma już kuriera.";

    private final ZlecenieRepository zlecenia;
    private final KontoRepository konta;
    private final AnulowanieService anulowanie;
    private final PowiadomienieService powiadomienia;
    private final Clock clock;

    public WolneZleceniaService(ZlecenieRepository zlecenia, KontoRepository konta,
                                AnulowanieService anulowanie, PowiadomienieService powiadomienia, Clock clock) {
        this.zlecenia = zlecenia;
        this.konta = konta;
        this.anulowanie = anulowanie;
        this.powiadomienia = powiadomienia;
        this.clock = clock;
    }

    /** Filtry listy (KA2); null = bez filtra. */
    public record Filtr(LocalDate dzien, Long strefaId, OknoOdbioru okno) {
        public static final Filtr BRAK = new Filtr(null, null, null);
    }

    /**
     * KA1, KA2: wolne zlecenia od dziś, bez tych, których dzisiejsze okno już się skończyło.
     * Kolejność: dzień, okno, numer (ustala zapytanie).
     */
    @Transactional(readOnly = true)
    public List<Zlecenie> wolne(Filtr filtr) {
        LocalDate dzis = LocalDate.now(clock);
        return zlecenia.wolne(dzis, filtr.dzien(), filtr.strefaId(), filtr.okno()).stream()
                .filter(this::oknoNieMinelo)
                .toList();
    }

    /** Dni do wyboru w filtrze: od dziś do 7 dni naprzód, czyli tyle, ile można zamówić [Z-5]. */
    public List<LocalDate> dniDoFiltra() {
        LocalDate dzis = LocalDate.now(clock);
        return IntStream.rangeClosed(0, 7).mapToObj(dzis::plusDays).toList();
    }

    /** KA6: moje zlecenia na kolejne dni (dzisiejsze są w „Moje kursy”, US-KUR-01). */
    @Transactional(readOnly = true)
    public List<Zlecenie> mojeNaKolejneDni(String emailKuriera) {
        return zlecenia.nadchodzaceKuriera(emailKuriera, LocalDate.now(clock));
    }

    /**
     * KA3–KA5: kurier bierze wolne zlecenie. Wiersz zlecenia jest zablokowany do końca transakcji,
     * więc z dwóch równoczesnych prób druga czeka i widzi już status PRZYPISANE.
     * @throws AccessDeniedException konto nie jest aktywnym kurierem (KA5)
     * @throws IllegalStateException zlecenie nie jest już wolne albo jego okno minęło (KA4)
     */
    @Transactional
    public Zlecenie wez(Long zlecenieId, String emailKuriera) {
        Konto kurier = konta.findByEmail(emailKuriera)
                .filter(k -> k.getRola() == Rola.KURIER && k.isAktywne())
                .orElseThrow(() -> new AccessDeniedException("Konto kuriera nie jest aktywne."));
        Zlecenie z = zlecenia.zablokujDoZmiany(zlecenieId)
                .orElseThrow(() -> new IllegalStateException("Nie ma takiego zlecenia."));
        if (!z.isWolne()) {
            throw new IllegalStateException(KTOS_BYL_SZYBSZY);
        }
        if (!oknoNieMinelo(z)) {
            throw new IllegalStateException("Okno odbioru tego zlecenia już minęło.");
        }
        z.przypiszKuriera(kurier, Instant.now(clock));   // ZAMOWIONE -> PRZYPISANE, wpis w historii
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Kurier " + kurier.getImie() + " przyjął Twoje zlecenie " + z.getNumer() + ".",
                "/klient/zlecenia/" + z.getId());
        return z;
    }

    /** KA7: czy pokazać przycisk „Rezygnuję” (ta sama granica co anulowanie przez klienta [Z-9]). */
    public boolean moznaZrezygnowac(Zlecenie z) {
        return z.getStatus() == StatusZlecenia.PRZYPISANE && anulowanie.przedTerminem(z);
    }

    /** Do kiedy można zrezygnować (do pokazania przy zleceniu). */
    public LocalDateTime terminRezygnacji(Zlecenie z) {
        return anulowanie.terminAnulowania(z);
    }

    /**
     * KA7, KA8: rezygnacja kuriera; zlecenie wraca na listę wolnych.
     * @throws AccessDeniedException zlecenie innego kuriera (KA8)
     * @throws IllegalStateException po terminie albo w złym statusie (KA7)
     */
    @Transactional
    public Zlecenie zrezygnuj(Long zlecenieId, String emailKuriera) {
        Zlecenie z = zlecenia.zablokujDoZmiany(zlecenieId)
                .filter(x -> x.getKurier() != null && x.getKurier().getEmail().equals(emailKuriera))
                .orElseThrow(() -> new AccessDeniedException("To nie jest Twoje zlecenie."));
        if (!moznaZrezygnowac(z)) {
            throw new IllegalStateException(
                    "Z tego zlecenia nie można już zrezygnować (termin mija o 20:00 dnia przed odbiorem).");
        }
        String imieKuriera = z.getKurier().getImie();
        z.zwolnijKuriera(Instant.now(clock));
        powiadomienia.wyslijDoAdminow(
                "Kurier " + imieKuriera + " zrezygnował ze zlecenia " + z.getNumer() + " — wróciło do wolnych.",
                "/admin/zlecenia");
        return z;
    }

    /** Dzisiejsze zlecenie jest wolne tylko do końca swojego okna; przyszłe zawsze. */
    private boolean oknoNieMinelo(Zlecenie z) {
        LocalDateTime koniecOkna = z.getDataOdbioru().atTime(z.getOkno().getDo());
        return LocalDateTime.now(clock).isBefore(koniecOkna);
    }
}
