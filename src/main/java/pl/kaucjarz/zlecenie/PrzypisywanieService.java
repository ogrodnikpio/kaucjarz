package pl.kaucjarz.zlecenie;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pl.kaucjarz.konto.Konto;
import pl.kaucjarz.konto.KontoRepository;
import pl.kaucjarz.konto.Rola;
import pl.kaucjarz.powiadomienie.PowiadomienieService;

/** Przypisywanie zleceń do kurierów przez admina (US-ADM-01). */
@Service
public class PrzypisywanieService {

    private final ZlecenieRepository zlecenia;
    private final KontoRepository konta;
    private final ZamowienieService zamowienia;
    private final PowiadomienieService powiadomienia;
    private final Clock clock;

    public PrzypisywanieService(ZlecenieRepository zlecenia, KontoRepository konta,
                                ZamowienieService zamowienia, PowiadomienieService powiadomienia, Clock clock) {
        this.zlecenia = zlecenia;
        this.konta = konta;
        this.zamowienia = zamowienia;
        this.powiadomienia = powiadomienia;
        this.clock = clock;
    }

    /**
     * KA2–KA5. Dla NIEODEBRANE trzeba podać nowy dzień i okno (KA4), dla pozostałych są ignorowane.
     * @throws IllegalArgumentException zły kurier albo termin (komunikat do pokazania adminowi)
     * @throws IllegalStateException status nie pozwala (KA5)
     */
    @Transactional
    public Zlecenie przypisz(Long zlecenieId, Long kurierId, LocalDate nowaData, OknoOdbioru noweOkno) {
        // ta sama blokada co przy braniu zlecenia przez kuriera (US-KUR-05 KA4): wygrywa pierwszy zapis
        Zlecenie z = zlecenia.zablokujDoZmiany(zlecenieId == null ? -1L : zlecenieId)
                .orElseThrow(() -> new IllegalArgumentException("Nie ma takiego zlecenia"));
        Konto kurier = konta.findById(kurierId == null ? -1L : kurierId)
                .filter(k -> k.getRola() == Rola.KURIER)
                .filter(Konto::isAktywne)   // US-KUR-03 KA5, US-KUR-05 KA5
                .orElseThrow(() -> new IllegalArgumentException("Wybierz kuriera z listy"));
        Instant teraz = Instant.now(clock);

        if (z.getStatus() == StatusZlecenia.NIEODEBRANE) {
            // nowy termin według tych samych zasad co przy zamówieniu [Z-5]
            if (nowaData == null || noweOkno == null || !zamowienia.dostepneDni().contains(nowaData)) {
                throw new IllegalArgumentException("Podaj nowy dzień (od jutra do 7 dni naprzód) i okno odbioru");
            }
            z.przypiszPonownie(kurier, nowaData, noweOkno, teraz);
        } else {
            z.przypiszKuriera(kurier, teraz);
        }
        powiadomienia.wyslij(z.getKlient().getEmail(),
                "Do zlecenia " + z.getNumer() + " przypisano kuriera (" + kurier.getImie() + ").",
                "/klient/zlecenia/" + z.getId());
        powiadomienia.wyslij(kurier.getEmail(),
                "Przypisano Ci kurs " + z.getNumer() + " (" + z.getDataOdbioru() + ", " + z.getOkno().getEtykieta() + ").",
                "/kurier");
        return z;
    }
}
