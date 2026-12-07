package sk.euba.ubyt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import sk.euba.ubyt.domain.BodovaTabulka;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.service.PoradieService;

// Automatizované testy bez GUI pre UC.03 Vypočítať poradie (S.04, S.09c)
class BodovaTabulkaAndPoradieTest {

    @Test
    void vypocetBodovPodlaKontrolnehoPrikladuS04() {
        // Príklad z požiadavky S.04: VŠP 1,85, 100 km, Bs = 0, Bz = 20 -> 198,75
        double body = BodovaTabulka.body(1.85, 100, false, true);
        assertThat(body).isEqualTo(198.75);

        // Hranica vzdialenosti: nad 100 km sa započítava najviac 100 bodov, záporné km = 0
        assertThat(BodovaTabulka.zaVzdialenost(250)).isEqualTo(100.0);
        assertThat(BodovaTabulka.zaVzdialenost(-10)).isEqualTo(0.0);

        // Oba bonusy naraz (VŠP 1,00 -> 100 b. + 50 km -> 50 b. + 20 + 20 = 190,00)
        assertThat(BodovaTabulka.body(1.00, 50, true, true)).isEqualTo(190.00);

        // UC.03 A2: študent 1. ročníka bez VŠP -> 0,00 b. za prospech (hodnotí sa vzdialenosť + bonusy)
        assertThat(BodovaTabulka.zaProspech(null)).isEqualTo(0.0);
        assertThat(BodovaTabulka.body(null, 80, true, false)).isEqualTo(100.00);
    }

    @Test
    void zoradeniePodlaBodovRovnostPodlaCasuARucnePoradie() {
        Ziadost z1 = ziadost("s1", 180.0, LocalDateTime.of(2026, 6, 2, 10, 0), null);
        Ziadost z2 = ziadost("s2", 180.0, LocalDateTime.of(2026, 6, 1, 9, 0), null);
        Ziadost z3 = ziadost("s3", 150.0, LocalDateTime.of(2026, 6, 3, 12, 0), 1); // ručne na 1. miesto

        List<Ziadost> zoznam = new ArrayList<>(List.of(z1, z2, z3));
        PoradieService.zorad(zoznam);

        // z3 má ručné poradie 1, z2 a z1 majú rovnaké body ale z2 bola podaná skôr
        assertThat(zoznam).extracting(Ziadost::getMeno).containsExactly("s3", "s2", "s1");
    }

    private static Ziadost ziadost(String meno, double body, LocalDateTime podana, Integer rucnePoradie) {
        Ziadost z = new Ziadost();
        z.setMeno(meno);
        z.setBody(body);
        z.setPodana(podana);
        z.setRucnePoradie(rucnePoradie);
        return z;
    }
}
