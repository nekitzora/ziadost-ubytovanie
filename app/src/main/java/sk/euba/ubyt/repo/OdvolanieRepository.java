package sk.euba.ubyt.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.Odvolanie;
import sk.euba.ubyt.domain.StavOdvolania;

public interface OdvolanieRepository extends JpaRepository<Odvolanie, Long> {

    List<Odvolanie> findAllByOrderByPodaneDesc();

    List<Odvolanie> findByStavOrderByPodaneAsc(StavOdvolania stav);

    long countByStav(StavOdvolania stav);
}
