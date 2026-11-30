package sk.euba.ubyt.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.ObdobiePodavania;

public interface ObdobieRepository extends JpaRepository<ObdobiePodavania, Long> {

    // Aktuálne obdobie = obdobie s najneskorším začiatkom
    Optional<ObdobiePodavania> findFirstByOrderByZaciatokDesc();

    List<ObdobiePodavania> findAllByOrderByZaciatokDesc();
}
