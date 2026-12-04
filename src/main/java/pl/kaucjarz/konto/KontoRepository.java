package pl.kaucjarz.konto;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Dostęp do tabeli KONTO. Spring sam generuje zapytania z nazw metod. */
public interface KontoRepository extends JpaRepository<Konto, Long> {

    Optional<Konto> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Np. lista kurierów do wyboru przy przypisywaniu (US-ADM-01). */
    java.util.List<Konto> findByRolaOrderByImie(Rola rola);

    /** Aktywne konta danej roli; puste pole status (stare wiersze) liczymy jako aktywne (US-KUR-03 KA5). */
    @org.springframework.data.jpa.repository.Query(
            "select k from Konto k where k.rola = :rola and (k.status is null or k.status = pl.kaucjarz.konto.StatusKonta.AKTYWNE) order by k.imie")
    java.util.List<Konto> aktywneWRoli(@org.springframework.data.repository.query.Param("rola") Rola rola);

    /** Zgłoszenia kurierów czekające na decyzję admina, od najstarszych (US-KUR-03 KA4). */
    java.util.List<Konto> findByRolaAndStatusOrderByUtworzonoAt(Rola rola, StatusKonta status);

    /** US-KUR-03 KA7: konta z dzielnicą zapisaną jeszcze w starej kolumnie (do przeniesienia). */
    java.util.List<Konto> findByStrefaKurieraStaraIsNotNull();
}
