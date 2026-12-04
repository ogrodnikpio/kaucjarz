package pl.kaucjarz.zlecenie;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ZlecenieRepository extends JpaRepository<Zlecenie, Long> {

    /** Zlecenie tylko wtedy, gdy należy do danego klienta (cudzych nie pokazujemy). */
    /** @EntityGraph: od razu dociąga historię statusów, bo szczegóły zlecenia ją pokazują. */
    @EntityGraph(attributePaths = "historia")
    Optional<Zlecenie> findByIdAndKlientEmail(Long id, String email);

    /** „Moje zlecenia”, od najnowszych (US-B2C-04 KA1). */
    List<Zlecenie> findByKlientEmailOrderByZamowionoAtDescIdDesc(String email);

    boolean existsByKlientEmail(String email);

    /**
     * Kursy kuriera na dany dzień (US-KUR-01 KA1). Bez ANULOWANE (KA3, US-B2C-08 KA2).
     * Kolejność (zakończone na dole) ustala KursyKurieraService.
     */
    @Query("""
            select z from Zlecenie z
              join fetch z.klient
            where z.kurier.email = :email
              and z.dataOdbioru = :dzien
              and z.status <> pl.kaucjarz.zlecenie.StatusZlecenia.ANULOWANE
            """)
    List<Zlecenie> kursyKuriera(@Param("email") String email, @Param("dzien") java.time.LocalDate dzien);

    /** Kurs tylko wtedy, gdy jest przypisany do tego kuriera (US-KUR-02 KA6). Klient dociągany, bo widać jego imię. */
    @EntityGraph(attributePaths = "klient")
    Optional<Zlecenie> findByIdAndKurierEmail(Long id, String email);

    /** Zlecenie z klientem (hub pokazuje imię klienta). Słowo „WithKlient” Spring pomija, liczy się „ById”. */
    @EntityGraph(attributePaths = "klient")
    Optional<Zlecenie> findWithKlientById(Long id);

    /** US-KUR-04 KA3: zlecenia kuriera czekające na paragon z punktu zwrotu (także z poprzednich dni). */
    @EntityGraph(attributePaths = "klient")
    List<Zlecenie> findByKurierEmailAndStatusAndCelDostawyOrderByDataOdbioruAscIdAsc(
            String email, StatusZlecenia status, CelDostawy cel);

    boolean existsByKurierEmailAndDataOdbioru(String email, java.time.LocalDate dzien);

    /**
     * Zlecenia dla admina (US-ADM-01) w podanych statusach, opcjonalnie z jednego dnia.
     * "join fetch" od razu dociąga strefę i kuriera, bo widok je pokazuje.
     * ANULOWANE nie podajemy w statusach, więc admin ich nie widzi (US-B2C-08 KA2).
     */
    @Query("""
            select z from Zlecenie z
              join fetch z.strefa
              left join fetch z.kurier
            where z.status in :statusy
              and (:dzien is null or z.dataOdbioru = :dzien)
            order by z.dataOdbioru, z.okno, z.id
            """)
    List<Zlecenie> dlaAdmina(@Param("statusy") java.util.Collection<StatusZlecenia> statusy,
                             @Param("dzien") java.time.LocalDate dzien);
}
