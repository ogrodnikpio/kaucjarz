package pl.kaucjarz.rozliczenie;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StawkaKurieraRepository extends JpaRepository<StawkaKuriera, Long> {

    /** Aktualna stawka = najnowsza wersja (US-ADM-04 KA1). */
    Optional<StawkaKuriera> findFirstByOrderByObowiazujeOdDescIdDesc();
}
