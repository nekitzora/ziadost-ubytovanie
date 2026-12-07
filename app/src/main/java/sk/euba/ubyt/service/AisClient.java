package sk.euba.ubyt.service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Klient simulovaného AIS (WireMock). Systém z AIS iba číta (E.04).
@Component
public class AisClient {

    public record AisStudent(String login, String meno, String priezvisko, String email,
                             int rocnik, Double vsp, String program) {}

    private final RestClient rest;

    public AisClient(@Value("${ais.url}") String aisUrl) {
        this.rest = RestClient.create(aisUrl);
    }

    public Optional<AisStudent> student(String login) {
        try {
            return Optional.ofNullable(rest.get().uri("/api/students/{login}", login).retrieve().body(AisStudent.class));
        } catch (RestClientException e) {
            return Optional.empty();
        }
    }

    // Vyhodí výnimku, ak AIS nie je dostupný (používa DataSeeder na opakovanie)
    public List<AisStudent> vsetci() {
        AisStudent[] studenti = rest.get().uri("/api/students").retrieve().body(AisStudent[].class);
        return studenti == null ? List.of() : Arrays.asList(studenti);
    }

    public Map<String, AisStudent> mapa() {
        try {
            return vsetci().stream().collect(Collectors.toMap(AisStudent::login, Function.identity()));
        } catch (RestClientException e) {
            return Map.of();
        }
    }

    public List<String> programy() {
        try {
            String[] programy = rest.get().uri("/api/programs").retrieve().body(String[].class);
            return programy == null ? List.of() : Arrays.asList(programy);
        } catch (RestClientException e) {
            return List.of();
        }
    }
}
