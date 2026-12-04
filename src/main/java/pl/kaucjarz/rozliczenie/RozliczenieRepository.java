package pl.kaucjarz.rozliczenie;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RozliczenieRepository extends JpaRepository<Rozliczenie, Long> {

    Optional<Rozliczenie> findByZlecenieId(Long zlecenieId);

    /** Rozliczenia kilku zleceń naraz (historia klienta, US-B2C-05 KA2). */
    java.util.List<Rozliczenie> findByZlecenieIdIn(java.util.Collection<Long> zlecenieIds);
}
