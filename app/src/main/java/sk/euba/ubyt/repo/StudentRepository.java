package sk.euba.ubyt.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.Student;

public interface StudentRepository extends JpaRepository<Student, String> {
}
