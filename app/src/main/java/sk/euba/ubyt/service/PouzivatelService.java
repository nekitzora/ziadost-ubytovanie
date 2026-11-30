package sk.euba.ubyt.service;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.Administrator;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.repo.AdministratorRepository;
import sk.euba.ubyt.repo.StudentRepository;

// Prevezme identitu z univerzitného autentifikačného systému (Keycloak)
@Service
@RequiredArgsConstructor
public class PouzivatelService {

    private final StudentRepository studenti;
    private final AdministratorRepository administratori;

    @Transactional
    public Student student(OidcUser user) {
        return studenti.findById(user.getPreferredUsername()).orElseGet(() -> studenti.save(
                new Student(user.getPreferredUsername(), user.getGivenName(), user.getFamilyName(), user.getEmail())));
    }

    @Transactional
    public Administrator administrator(OidcUser user) {
        return administratori.findById(user.getPreferredUsername()).orElseGet(() -> administratori.save(
                new Administrator(user.getPreferredUsername(), user.getGivenName(), user.getFamilyName())));
    }
}
