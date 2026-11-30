package sk.euba.ubyt.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.Ziadost;

public interface ZiadostRepository extends JpaRepository<Ziadost, Long> {

    List<Ziadost> findByObdobie(ObdobiePodavania obdobie);

    List<Ziadost> findByObdobieOrderByPoradieAsc(ObdobiePodavania obdobie);

    Optional<Ziadost> findByStudentAndObdobie(Student student, ObdobiePodavania obdobie);

    List<Ziadost> findByStudentOrderByPodanaDesc(Student student);

    long countByObdobie(ObdobiePodavania obdobie);
}
