package pl.kaucjarz.konto;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-KUR-03 KA7: jednorazowe przeniesienie danych w bazie z poprzedniej wersji aplikacji.
 * Dawniej kurier miał jedną dzielnicę w kolumnie KONTO.STREFA_KURIERA; teraz ma listę w tabeli
 * KONTO_STREFA_KURIERA. Przy starcie przenosimy starą wartość i czyścimy kolumnę, więc kolejne
 * uruchomienia nic już nie robią. Dzięki temu nie trzeba usuwać katalogu data/.
 * Działa przed danymi demo (najwyższy priorytet).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MigracjaStrefKuriera implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracjaStrefKuriera.class);

    private final KontoRepository konta;

    public MigracjaStrefKuriera(KontoRepository konta) {
        this.konta = konta;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        przenies();
    }

    /** Zwraca liczbę zmienionych kont (do testu i do logu). */
    @Transactional
    public int przenies() {
        List<Konto> doPrzeniesienia = konta.findByStrefaKurieraStaraIsNotNull();
        int zmienione = 0;
        for (Konto k : doPrzeniesienia) {
            if (k.przeniesStaraStrefeKuriera()) {
                zmienione++;
            }
        }
        if (zmienione > 0) {
            log.info("Migracja: przeniesiono dzielnicę kuriera na listę dzielnic w {} kontach", zmienione);
        }
        return zmienione;
    }
}
