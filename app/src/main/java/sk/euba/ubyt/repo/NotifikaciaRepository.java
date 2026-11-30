package sk.euba.ubyt.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.Notifikacia;
import sk.euba.ubyt.domain.Student;

public interface NotifikaciaRepository extends JpaRepository<Notifikacia, Long> {

    List<Notifikacia> findAllByOrderByCasDesc();

    List<Notifikacia> findByZiadost_StudentOrderByCasDesc(Student student);
}
