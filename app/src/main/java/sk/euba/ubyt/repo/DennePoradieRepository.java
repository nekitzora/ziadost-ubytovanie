package sk.euba.ubyt.repo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.DennePoradie;
import sk.euba.ubyt.domain.Ziadost;

public interface DennePoradieRepository extends JpaRepository<DennePoradie, Long> {

    Optional<DennePoradie> findByZiadostAndDatum(Ziadost ziadost, LocalDate datum);

    // Posledný záznam o polnoci (dnes alebo skôr)
    Optional<DennePoradie> findFirstByZiadostAndDatumLessThanEqualOrderByDatumDesc(Ziadost ziadost, LocalDate datum);

    List<DennePoradie> findByZiadostOrderByDatumAsc(Ziadost ziadost);
}
