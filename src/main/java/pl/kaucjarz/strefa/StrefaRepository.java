package pl.kaucjarz.strefa;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StrefaRepository extends JpaRepository<Strefa, Long> {

    /** Aktywna strefa, do której należy kod pocztowy (albo pusto). */
    @Query("select s from Strefa s join s.kody k where k = :kod and s.aktywna = true")
    Optional<Strefa> znajdzAktywnaDlaKodu(@Param("kod") String kod);

    List<Strefa> findByAktywnaTrueOrderByNazwa();

    boolean existsByNazwa(String nazwa);

    /** US-ADM-03 KA5: które z podanych kodów są już w innej aktywnej strefie (pomija strefę o id = pomin). */
    @Query("select k from Strefa s join s.kody k where s.aktywna = true and k in :kody and s.id <> :pomin")
    List<String> kodyZajeteWInnychAktywnych(@Param("kody") Collection<String> kody, @Param("pomin") Long pomin);

    List<Strefa> findAllByOrderByNazwa();
}
