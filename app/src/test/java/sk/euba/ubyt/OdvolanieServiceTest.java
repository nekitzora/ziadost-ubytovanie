package sk.euba.ubyt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import sk.euba.ubyt.domain.Administrator;
import sk.euba.ubyt.domain.Notifikacia;
import sk.euba.ubyt.domain.Odvolanie;
import sk.euba.ubyt.domain.StavOdvolania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.VysledokOdvolania;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DovodOdvolaniaRepository;
import sk.euba.ubyt.repo.NotifikaciaRepository;
import sk.euba.ubyt.repo.OdvolanieRepository;
import sk.euba.ubyt.service.NotifikaciaService;
import sk.euba.ubyt.service.OdvolanieService;

// Automatizované testy bez GUI pre UC.05 Podať odvolanie a UC.06 Prehodnotiť odvolanie (S.06, M4 + M6)
class OdvolanieServiceTest {

    @Test
    void podajARozhodniOdvolanieZmeniStavZiadosti() {
        List<Odvolanie> ulozeneOdvolania = new ArrayList<>();
        List<Notifikacia> ulozeneNotifikacie = new ArrayList<>();
        OdvolanieService odvolanieService = vytvorSluzbu(ulozeneOdvolania, ulozeneNotifikacie);

        Ziadost z = new Ziadost();
        z.setStudent(new Student("student3", "Cyril", "Horváth", "student3@student.euba.sk"));
        z.setStav(StavZiadosti.ZAMIETNUTA);
        z.setRozhodnuta(LocalDateTime.now().minusDays(2));

        Odvolanie o = odvolanieService.podaj(z, null, "Prosím o prehodnotenie vzdialenosti trvalého bydliska.");
        assertThat(o.getStav()).isEqualTo(StavOdvolania.PREHODNOCUJE_SA);
        assertThat(z.getOdvolanie()).isSameAs(o);
        assertThat(ulozeneOdvolania).hasSize(1);
        assertThat(ulozeneNotifikacie).hasSize(1);

        Administrator admin = new Administrator("admin1", "Peter", "Kováč");
        odvolanieService.rozhodni(o, admin, VysledokOdvolania.ZMENENE);

        assertThat(o.getStav()).isEqualTo(StavOdvolania.VYBAVENE);
        assertThat(o.getVysledok()).isEqualTo(VysledokOdvolania.ZMENENE);
        assertThat(o.getPrehodnotil()).isSameAs(admin);
        assertThat(z.getStav()).isEqualTo(StavZiadosti.PRIJATA);
        assertThat(ulozeneNotifikacie).hasSize(2);
        assertThat(ulozeneNotifikacie.get(1).getText()).contains("Prijatá");
    }

    @Test
    void podajOdvolaniePoLehoteAleboSKratkymDovodomZlyha() {
        OdvolanieService odvolanieService = vytvorSluzbu(new ArrayList<>(), new ArrayList<>());

        Ziadost poLehote = new Ziadost();
        poLehote.setStudent(new Student("student3", "Cyril", "Horváth", "student3@student.euba.sk"));
        poLehote.setStav(StavZiadosti.ZAMIETNUTA);
        poLehote.setRozhodnuta(LocalDateTime.now().minusDays(12)); // po 10-dňovej lehote

        assertThatThrownBy(() -> odvolanieService.podaj(poLehote, null, "Dostatočne dlhý vlastný dôvod odvolania."))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Lehota na podanie odvolania uplynula");

        Ziadost vLehote = new Ziadost();
        vLehote.setStudent(new Student("student3", "Cyril", "Horváth", "student3@student.euba.sk"));
        vLehote.setStav(StavZiadosti.ZAMIETNUTA);
        vLehote.setRozhodnuta(LocalDateTime.now().minusDays(1));

        assertThatThrownBy(() -> odvolanieService.podaj(vLehote, null, "Krátky"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("10 až 1 000 znakov");
    }

    private static OdvolanieService vytvorSluzbu(List<Odvolanie> odvolaniaStore, List<Notifikacia> notifikacieStore) {
        OdvolanieRepository odvRepo = (OdvolanieRepository) Proxy.newProxyInstance(
                OdvolanieRepository.class.getClassLoader(),
                new Class<?>[] { OdvolanieRepository.class },
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        Odvolanie o = (Odvolanie) args[0];
                        odvolaniaStore.add(o);
                        return o;
                    }
                    return Optional.empty();
                });

        DovodOdvolaniaRepository dovRepo = (DovodOdvolaniaRepository) Proxy.newProxyInstance(
                DovodOdvolaniaRepository.class.getClassLoader(),
                new Class<?>[] { DovodOdvolaniaRepository.class },
                (proxy, method, args) -> Optional.empty());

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

        return new OdvolanieService(odvRepo, dovRepo, new NotifikaciaService(notifRepo));
    }
}
