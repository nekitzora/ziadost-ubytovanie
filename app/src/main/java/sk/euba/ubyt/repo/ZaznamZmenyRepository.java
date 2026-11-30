package sk.euba.ubyt.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.ZaznamZmeny;
import sk.euba.ubyt.domain.Ziadost;

public interface ZaznamZmenyRepository extends JpaRepository<ZaznamZmeny, Long> {

    List<ZaznamZmeny> findAllByOrderByCasDesc();

    List<ZaznamZmeny> findByZiadostOrderByCasDesc(Ziadost ziadost);
}
