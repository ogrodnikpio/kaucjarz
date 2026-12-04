package pl.kaucjarz.rozliczenie;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CennikRepository extends JpaRepository<Cennik, Long> {

    /** Aktualny cennik = najnowsza wersja. */
    Optional<Cennik> findFirstByOrderByObowiazujeOdDescIdDesc();
}
