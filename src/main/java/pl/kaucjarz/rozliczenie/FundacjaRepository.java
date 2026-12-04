package pl.kaucjarz.rozliczenie;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FundacjaRepository extends JpaRepository<Fundacja, Long> {

    List<Fundacja> findAllByOrderByNazwa();

    boolean existsByNazwa(String nazwa);
}
