package sk.euba.ubyt;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import sk.euba.ubyt.domain.Notifikacia;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DennePoradieRepository;
import sk.euba.ubyt.repo.NotifikaciaRepository;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AisClient.AisStudent;
import sk.euba.ubyt.service.NotifikaciaService;
import sk.euba.ubyt.service.PoradieService;
import sk.euba.ubyt.service.ZiadostForm;
import sk.euba.ubyt.service.ZiadostService;

// Automatizované testy bez GUI pre UC.02 Podať žiadosť o ubytovanie (S.02, S.03, M2 + M3 + M6)
class ZiadostServiceTest {

    @Test
    void podajPlatnuZiadostDoplniAisPrepocitaPoradieAOdosleNotifikaciu() {
        List<Ziadost> ulozeneZiadosti = new ArrayList<>();
        List<Notifikacia> ulozeneNotifikacie = new ArrayList<>();
        ZiadostService ziadostService = vytvorSluzbu(ulozeneZiadosti, ulozeneNotifikacie);

        Student student = new Student("student2", "Boris", "Novák", "student2@student.euba.sk");
        ObdobiePodavania obdobie = new ObdobiePodavania("2026/2027", LocalDateTime.now().minusDays(5), LocalDateTime.now().plusDays(10), null);
        AisStudent ais = new AisStudent("student2", "Boris", "Novák", "student2@student.euba.sk", 3, 1.85, "Aplikovaná informatika");

        ZiadostForm form = new ZiadostForm();
        form.setMeno("Boris");
        form.setPriezvisko("Novák");
        form.setRodneCislo("030512/1234"); // 0305121234 % 11 == 0
        form.setProgram("Aplikovaná informatika");
        form.setVzdialenostKm("100");
        form.setBonusSocialny(false);
        form.setBonusZdravotny(true);

        List<String> chyby = ziadostService.validuj(form, student, obdobie, List.of("Aplikovaná informatika", "Financie"));
        assertThat(chyby).isEmpty();

        Ziadost ulozena = ziadostService.podaj(student, obdobie, form, ais);

        assertThat(ulozena.getStav()).isEqualTo(StavZiadosti.PODANA);
        assertThat(ulozena.getRocnik()).isEqualTo(3);
        assertThat(ulozena.getVsp()).isEqualTo(1.85);
        assertThat(ulozena.getRodneCislo()).isEqualTo("0305121234");
        assertThat(ulozena.getBody()).isEqualTo(198.75);
        assertThat(ulozena.getPoradie()).isEqualTo(1);
        assertThat(ulozeneZiadosti).hasSize(1);
        assertThat(ulozeneNotifikacie).hasSize(1);
        assertThat(ulozeneNotifikacie.get(0).getText()).contains("bola podaná");
    }

    @Test
    void validujOdmietnePorusenePodmienkyS03() {
        Student student = new Student("student1", "Anna", "Študentová", "student1@student.euba.sk");
        ObdobiePodavania obdobie = new ObdobiePodavania("2026/2027", LocalDateTime.now().minusDays(5), LocalDateTime.now().plusDays(10), null);

        Ziadost existujuca = new Ziadost();
        existujuca.setStudent(student);
        existujuca.setObdobie(obdobie);
        List<Ziadost> ulozeneZiadosti = new ArrayList<>(List.of(existujuca));
        ZiadostService ziadostService = vytvorSluzbu(ulozeneZiadosti, new ArrayList<>());

        ZiadostForm form = new ZiadostForm();
        form.setMeno("Anna");
        form.setPriezvisko("Študentová");
        form.setRodneCislo("0305121231"); // nedeliteľné 11 -> (b)
        form.setProgram("Neexistujúci program"); // nie je v AIS -> (c)
        form.setVzdialenostKm("-15"); // záporná vzdialenosť -> (e)
        form.setBonusSocialny(null); // chýbajúci povinný údaj -> (a)
        form.setBonusZdravotny(false);

        List<String> chyby = ziadostService.validuj(form, student, obdobie, List.of("Aplikovaná informatika"));

        assertThat(chyby).hasSize(5);
        assertThat(chyby).anyMatch(c -> c.startsWith("(a)"));
        assertThat(chyby).anyMatch(c -> c.startsWith("(b)"));
        assertThat(chyby).anyMatch(c -> c.startsWith("(c)"));
        assertThat(chyby).anyMatch(c -> c.startsWith("(d)"));
        assertThat(chyby).anyMatch(c -> c.startsWith("(e)"));
    }

    private static ZiadostService vytvorSluzbu(List<Ziadost> ziadostiStore, List<Notifikacia> notifikacieStore) {
        ZiadostRepository ziadostRepo = (ZiadostRepository) Proxy.newProxyInstance(
                ZiadostRepository.class.getClassLoader(),
                new Class<?>[] { ZiadostRepository.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "save" -> {
                        Ziadost z = (Ziadost) args[0];
                        ziadostiStore.add(z);
                        yield z;
                    }
                    case "findByObdobie" -> ziadostiStore.stream().filter(z -> z.getObdobie() == args[0]).toList();
                    case "findByStudentAndObdobie" -> ziadostiStore.stream()
                            .filter(z -> z.getStudent() == args[0] && z.getObdobie() == args[1]).findFirst();
                    default -> Optional.empty();
                });

        NotifikaciaRepository notifRepo = (NotifikaciaRepository) Proxy.newProxyInstance(
                NotifikaciaRepository.class.getClassLoader(),
                new Class<?>[] { NotifikaciaRepository.class },
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        Notifikacia n = (Notifikacia) args[0];
                        notifikacieStore.add(n);
                        return n;
                    }
                    return null;
                });

        ObdobieRepository obdobieRepo = (ObdobieRepository) Proxy.newProxyInstance(
                ObdobieRepository.class.getClassLoader(),
                new Class<?>[] { ObdobieRepository.class },
                (proxy, method, args) -> Optional.empty());

        DennePoradieRepository denneRepo = (DennePoradieRepository) Proxy.newProxyInstance(
                DennePoradieRepository.class.getClassLoader(),
                new Class<?>[] { DennePoradieRepository.class },
                (proxy, method, args) -> Optional.empty());

        PoradieService poradieService = new PoradieService(ziadostRepo, obdobieRepo, denneRepo);
        NotifikaciaService notifikaciaService = new NotifikaciaService(notifRepo);
        return new ZiadostService(ziadostRepo, poradieService, notifikaciaService);
    }
}
