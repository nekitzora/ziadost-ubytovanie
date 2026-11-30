package sk.euba.ubyt.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import sk.euba.ubyt.domain.Administrator;

public interface AdministratorRepository extends JpaRepository<Administrator, String> {
}
