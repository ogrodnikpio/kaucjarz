package pl.kaucjarz.rozliczenie;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperacjaKurieraRepository extends JpaRepository<OperacjaKuriera, Long> {

    /** Ile kurier ma oddać firmie, w groszach (0, gdy nie ma operacji). US-KUR-04 KA6. */
    @Query("select coalesce(sum(o.kwotaGroszy), 0) from OperacjaKuriera o where o.kurier.email = :email")
    long saldoGroszy(@Param("email") String email);

    @Query("select coalesce(sum(o.kwotaGroszy), 0) from OperacjaKuriera o where o.kurier.id = :id")
    long saldoGroszy(@Param("id") Long kurierId);

    /** Historia kuriera od najnowszych; zlecenie dociągane od razu (numer w widoku). */
    @EntityGraph(attributePaths = "zlecenie")
    List<OperacjaKuriera> findByKurierEmailOrderByKiedyDescIdDesc(String email);

    @EntityGraph(attributePaths = "zlecenie")
    List<OperacjaKuriera> findByKurierIdOrderByKiedyDescIdDesc(Long kurierId);

    /**
     * US-ADM-04 KA3: kurierzy, którzy mają coś do oddania, od największej kwoty.
     * "select new" tworzy od razu rekord DlugKuriera z wyniku zapytania.
     */
    @Query("""
            select new pl.kaucjarz.rozliczenie.DlugKuriera(k.id, k.imie, k.email, sum(o.kwotaGroszy))
            from OperacjaKuriera o join o.kurier k
            group by k.id, k.imie, k.email
            having sum(o.kwotaGroszy) > 0
            order by sum(o.kwotaGroszy) desc, k.imie
            """)
    List<DlugKuriera> dlugi();
}
