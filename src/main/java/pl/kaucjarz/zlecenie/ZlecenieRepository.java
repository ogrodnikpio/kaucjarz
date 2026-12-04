package pl.kaucjarz.zlecenie;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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
     * "join fetch" od razu dociąga strefę, klienta i kuriera, bo widoki je pokazują (hub: imię klienta).
     * ANULOWANE nie podajemy w statusach, więc admin ich nie widzi (US-B2C-08 KA2).
     */
    @Query("""
            select z from Zlecenie z
              join fetch z.strefa
              join fetch z.klient
              left join fetch z.kurier
            where z.status in :statusy
              and (:dzien is null or z.dataOdbioru = :dzien)
            order by z.dataOdbioru, z.okno, z.id
            """)
    List<Zlecenie> dlaAdmina(@Param("statusy") java.util.Collection<StatusZlecenia> statusy,
                             @Param("dzien") java.time.LocalDate dzien);

    /**
     * Zlecenie zablokowane do zmiany do końca transakcji (SELECT ... FOR UPDATE), US-KUR-05 KA4.
     * Druga osoba, która bierze to samo zlecenie, czeka, aż pierwsza skończy, i widzi już nowy status.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select z from Zlecenie z where z.id = :id")
    Optional<Zlecenie> zablokujDoZmiany(@Param("id") Long id);

    /**
     * Wolne zlecenia od podanego dnia (US-KUR-05 KA1, KA2): ZAMOWIONE bez kuriera, z opcjonalnymi filtrami.
     * Zlecenia z dzisiejszym, już zakończonym oknem odrzuca WolneZleceniaService.
     */
    @Query("""
            select z from Zlecenie z
              join fetch z.strefa
            where z.status = pl.kaucjarz.zlecenie.StatusZlecenia.ZAMOWIONE
              and z.kurier is null
              and z.dataOdbioru >= :odDnia
              and (:dzien is null or z.dataOdbioru = :dzien)
              and (:strefaId is null or z.strefa.id = :strefaId)
              and (:okno is null or z.okno = :okno)
            order by z.dataOdbioru, z.okno, z.id
            """)
    List<Zlecenie> wolne(@Param("odDnia") java.time.LocalDate odDnia, @Param("dzien") java.time.LocalDate dzien,
                         @Param("strefaId") Long strefaId, @Param("okno") OknoOdbioru okno);

    /** US-KUR-05 KA6: moje przypisane zlecenia po podanym dniu (dzisiejsze są w „Moje kursy”). */
    @Query("""
            select z from Zlecenie z
              join fetch z.klient
            where z.kurier.email = :email
              and z.status = pl.kaucjarz.zlecenie.StatusZlecenia.PRZYPISANE
              and z.dataOdbioru > :poDniu
            order by z.dataOdbioru, z.okno, z.id
            """)
    List<Zlecenie> nadchodzaceKuriera(@Param("email") String email, @Param("poDniu") java.time.LocalDate poDniu);

    /** Wszystkie zlecenia ze strefą i klientem — do dashboardu statystyk admina (bez N+1). */
    @Query("""
            select z from Zlecenie z
              join fetch z.strefa
              join fetch z.klient
            """)
    List<Zlecenie> wszystkieZeStrefaIKlientem();
}
