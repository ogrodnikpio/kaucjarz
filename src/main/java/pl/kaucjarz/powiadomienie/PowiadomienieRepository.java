package pl.kaucjarz.powiadomienie;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PowiadomienieRepository extends JpaRepository<Powiadomienie, Long> {

    List<Powiadomienie> findTop50ByOdbiorcaEmailOrderByUtworzonoAtDescIdDesc(String odbiorcaEmail);

    long countByOdbiorcaEmailAndPrzeczytaneFalse(String odbiorcaEmail);

    Optional<Powiadomienie> findByIdAndOdbiorcaEmail(Long id, String odbiorcaEmail);

    boolean existsByOdbiorcaEmail(String odbiorcaEmail);

    @Modifying
    @Query("update Powiadomienie p set p.przeczytane = true where p.odbiorcaEmail = :email and p.przeczytane = false")
    int oznaczWszystkieJakoPrzeczytane(@Param("email") String email);
}
