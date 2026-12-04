package pl.kaucjarz.rozliczenie;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperacjaSaldaRepository extends JpaRepository<OperacjaSalda, Long> {

    /** Saldo klienta w groszach = suma operacji (0, gdy nie ma żadnych). */
    @Query("select coalesce(sum(o.kwotaGroszy), 0) from OperacjaSalda o where o.klient.email = :email")
    long saldoGroszy(@Param("email") String email);

    /** Historia operacji klienta od najnowszych; zlecenie dociągane od razu (numer w widoku). */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "zlecenie")
    List<OperacjaSalda> findByKlientEmailOrderByKiedyDescIdDesc(String email);

    boolean existsByKlientEmail(String email);
}
