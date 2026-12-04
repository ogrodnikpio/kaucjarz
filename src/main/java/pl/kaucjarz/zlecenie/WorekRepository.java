package pl.kaucjarz.zlecenie;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorekRepository extends JpaRepository<Worek, Long> {

    /** Wszystkie worki zlecenia (klient, kurier). */
    List<Worek> findByZlecenieIdOrderByKod(Long zlecenieId);

    /** Tylko worki zabrane przez kuriera: te liczy hub (US-ADM-02). */
    List<Worek> findByZlecenieIdAndOdebranyTrueOrderByKod(Long zlecenieId);

    /** Odebrane worki wielu zleceń naraz, do listy w hubie (US-ADM-02 KA1). */
    List<Worek> findByZlecenieIdInAndOdebranyTrueOrderByKod(Collection<Long> zlecenieIds);

    /** Najwyższy nadany kod (kody mają stałą długość, więc max tekstu = max liczby). */
    @org.springframework.data.jpa.repository.Query("select max(w.kod) from Worek w")
    java.util.Optional<String> najwyzszyKod();

    /** Szukanie worka po kodzie w hubie (US-ADM-02 KA1). Od razu dociąga zlecenie i klienta. */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"zlecenie", "zlecenie.klient"})
    java.util.Optional<Worek> findByKod(String kod);


}
