package sk.euba.ubyt.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sk.euba.ubyt.domain.Administrator;
import sk.euba.ubyt.domain.BodovaTabulka;
import sk.euba.ubyt.domain.DennePoradie;
import sk.euba.ubyt.domain.DovodOdvolania;
import sk.euba.ubyt.domain.Format;
import sk.euba.ubyt.domain.Kanal;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.Odvolanie;
import sk.euba.ubyt.domain.StavOdvolania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.VysledokOdvolania;
import sk.euba.ubyt.domain.ZaznamZmeny;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.AdministratorRepository;
import sk.euba.ubyt.repo.DennePoradieRepository;
import sk.euba.ubyt.repo.DovodOdvolaniaRepository;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.OdvolanieRepository;
import sk.euba.ubyt.repo.StudentRepository;
import sk.euba.ubyt.repo.ZaznamZmenyRepository;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AisClient.AisStudent;

/**
 * Pri prvom štarte (prázdna databáza) vytvorí testovacie údaje:
 * študentov zo simulovaného AIS, 3 obdobia podávania, žiadosti, rozhodnutia,
 * odvolania, záznamy o zmenách, denné poradie a notifikácie.
 *
 * Demo účty: student1 – podaná žiadosť (poradie a jeho zmena), student2 – bez žiadosti
 * (formulár), student3 – zamietnutá žiadosť (môže podať odvolanie), admin1 – administrátor.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final AisClient ais;
    private final StudentRepository studenti;
    private final AdministratorRepository administratori;
    private final ObdobieRepository obdobia;
    private final ZiadostRepository ziadosti;
    private final OdvolanieRepository odvolania;
    private final DovodOdvolaniaRepository dovody;
    private final DennePoradieRepository dennePoradie;
    private final ZaznamZmenyRepository zmeny;
    private final NotifikaciaService notifikacie;
    private final PoradieService poradie;

    private final Random rnd = new Random(42);
    private final Map<String, String> rodneCisla = new HashMap<>();
    private final Map<String, Integer> vzdialenosti = new HashMap<>();
    private final List<Ziadost> vsetky = new ArrayList<>();
    private final LocalDate dnes = LocalDate.now();

    private Administrator kovac;
    private Administrator horvathova;
    private List<DovodOdvolania> dovodyOdvolania;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (studenti.count() > 0) {
            return;
        }
        List<AisStudent> zoznam = nacitajAis();
        if (zoznam.isEmpty()) {
            log.warn("AIS nie je dostupný – testovacie údaje sa nevytvorili.");
            return;
        }

        kovac = administratori.save(new Administrator("admin1", "Peter", "Kováč"));
        horvathova = administratori.save(new Administrator("admin2", "Jana", "Horváthová"));
        dovodyOdvolania = dovody.saveAll(List.of(
                new DovodOdvolania("Nesprávne prevzatý VŠP z AIS"),
                new DovodOdvolania("Nezohľadnený bonus za sociálne zázemie"),
                new DovodOdvolania("Nezohľadnený bonus za zdravotný stav"),
                new DovodOdvolania("Zmena sociálnej situácie po podaní žiadosti")));

        Map<String, AisStudent> aisMapa = new LinkedHashMap<>();
        Map<String, Student> st = new LinkedHashMap<>();
        Kanal[] kanaly = {null, null, null, Kanal.PUSH, Kanal.OBA};
        for (AisStudent a : zoznam) {
            Student s = new Student(a.login(), a.meno(), a.priezvisko(), a.email());
            s.setKanal(kanaly[rnd.nextInt(kanaly.length)]);
            aisMapa.put(a.login(), a);
            st.put(a.login(), studenti.save(s));
        }
        st.get("student1").setKanal(Kanal.OBA);
        st.get("student3").setKanal(null);

        int rok = dnes.getMonthValue() >= 7 ? dnes.getYear() : dnes.getYear() - 1;
        ObdobiePodavania o2 = obdobia.save(new ObdobiePodavania(akRok(rok - 2),
                LocalDate.of(rok - 2, 9, 1).atStartOfDay(), LocalDate.of(rok - 2, 10, 31).atTime(23, 59), kovac));
        ObdobiePodavania o1 = obdobia.save(new ObdobiePodavania(akRok(rok - 1),
                LocalDate.of(rok - 1, 9, 1).atStartOfDay(), LocalDate.of(rok - 1, 10, 31).atTime(23, 59), horvathova));
        ObdobiePodavania o0 = obdobia.save(new ObdobiePodavania(akRok(rok),
                dnes.minusDays(30).atStartOfDay(), dnes.plusDays(21).atTime(23, 59), kovac));

        minulyRok(o2, 2, 0.4, st, aisMapa);
        minulyRok(o1, 1, 0.6, st, aisMapa);
        aktualnyRok(o0, st, aisMapa);
        vsetky.forEach(this::notifikuj);
        log.info("Testovacie údaje vytvorené: {} študentov, {} žiadostí.", st.size(), vsetky.size());
    }

    private void minulyRok(ObdobiePodavania o, int rokySpat, double podiel,
                           Map<String, Student> st, Map<String, AisStudent> aisMapa) {
        List<Ziadost> list = new ArrayList<>();
        for (AisStudent a : aisMapa.values()) {
            boolean demo = a.login().equals("student1") || (rokySpat == 1 && a.login().equals("student3"));
            int rocnik = a.rocnik() - rokySpat;
            if (a.login().equals("student2") || rocnik < 1 || (!demo && rnd.nextDouble() > podiel)) {
                continue;
            }
            double vsp = zaokruhli(Math.max(1.0, Math.min(3.8, a.vsp() + rnd.nextGaussian() * 0.2)));
            LocalDateTime podana = o.getZaciatok().toLocalDate().plusDays(rnd.nextInt(55)).atTime(8 + rnd.nextInt(12), rnd.nextInt(60));
            Ziadost z = ziadost(st.get(a.login()), a, o, rocnik, vsp, podana);
            if (a.login().equals("student1")) {
                z.setVsp(rokySpat == 2 ? 1.62 : 1.71);
                z.setBonusSocialny(true);
                z.setBonusZdravotny(false);
                z.setBody(BodovaTabulka.body(z));
            }
            list.add(z);
        }
        poradie.prepocitaj(o);
        list.sort(Comparator.comparing(Ziadost::getPoradie));
        LocalDateTime rozhodnuta = o.getKoniec().toLocalDate().plusDays(7).atTime(10, 0);
        for (int i = 0; i < list.size(); i++) {
            Ziadost z = list.get(i);
            StavZiadosti stav = i < list.size() * 0.6 ? StavZiadosti.PRIJATA : StavZiadosti.ZAMIETNUTA;
            if (z.getStudent().getLogin().equals("student1")) {
                stav = rokySpat == 2 ? StavZiadosti.PRIJATA : StavZiadosti.ZAMIETNUTA;
            }
            rozhodni(z, stav, rozhodnuta.plusMinutes(i * 3L), kovac);
            if (z.getStudent().getLogin().equals("student1") && stav == StavZiadosti.ZAMIETNUTA) {
                // V minulom roku student1 uspel s odvolaním
                odvolanie(z, dovodyOdvolania.get(0), null, rozhodnuta.plusDays(2).withHour(19),
                        VysledokOdvolania.ZMENENE, rozhodnuta.plusDays(9), horvathova);
            } else if (stav == StavZiadosti.ZAMIETNUTA && rnd.nextInt(100) < 15) {
                odvolanie(z, dovodyOdvolania.get(rnd.nextInt(dovodyOdvolania.size())), null,
                        rozhodnuta.plusDays(1 + rnd.nextInt(8)), VysledokOdvolania.POTVRDENE,
                        rozhodnuta.plusDays(12 + rnd.nextInt(5)), rnd.nextBoolean() ? kovac : horvathova);
            }
        }
    }

    private void aktualnyRok(ObdobiePodavania o, Map<String, Student> st, Map<String, AisStudent> aisMapa) {
        List<Ziadost> list = new ArrayList<>();
        Ziadost s1 = null;
        Ziadost s3 = null;
        for (AisStudent a : aisMapa.values()) {
            if (a.login().equals("student2")) {
                continue;   // student2 si žiadosť podá sám cez formulár
            }
            LocalDateTime podana = dnes.minusDays(1 + rnd.nextInt(29)).atTime(7 + rnd.nextInt(14), rnd.nextInt(60));
            Ziadost z = ziadost(st.get(a.login()), a, o, a.rocnik(), a.vsp(), podana);
            if (a.login().equals("student1")) {
                z.setPodana(dnes.minusDays(26).atTime(9, 15));
                z.setBonusSocialny(true);
                z.setBonusZdravotny(false);
                s1 = z;
            } else if (a.login().equals("student3")) {
                z.setPodana(dnes.minusDays(20).atTime(14, 40));
                z.setBonusSocialny(false);
                z.setBonusZdravotny(false);
                s3 = z;
            }
            list.add(z);
        }
        list.forEach(z -> z.setBody(BodovaTabulka.body(z)));

        Set<Ziadost> pouzite = new HashSet<>(List.of(s1, s3));
        List<Ziadost> ostatne = new ArrayList<>(list);
        ostatne.removeAll(pouzite);
        Collections.shuffle(ostatne, rnd);

        // Dnes podané žiadosti: dve s vyšším počtom bodov ako student1 => jeho poradie sa oproti polnoci zhorší
        double bodyS1 = s1.getBody();
        List<Ziadost> dnesne = new ArrayList<>();
        ostatne.stream().filter(z -> z.getBody() > bodyS1).limit(2).forEach(dnesne::add);
        ostatne.stream().filter(z -> z.getBody() < bodyS1).limit(2).forEach(dnesne::add);
        for (int i = 0; i < dnesne.size(); i++) {
            dnesne.get(i).setPodana(dnes.atStartOfDay().plusMinutes(25 + 41L * i));
        }
        pouzite.addAll(dnesne);

        // Nesúlad s AIS (S.09a): v AIS sa medzitým zmenil VŠP alebo ročník
        for (int i = 0; i < 3; i++) {
            Ziadost z = dalsia(ostatne, pouzite);
            z.setVsp(zaokruhli(Math.min(4.0, z.getVsp() + 0.18 + 0.07 * i)));
        }
        Ziadost zlyRocnik = dalsia(ostatne, pouzite);
        zlyRocnik.setRocnik(Math.max(1, zlyRocnik.getRocnik() - 1));

        // Opravy údajov administrátorom so záznamom (S.09b)
        Ziadost k1 = dalsia(ostatne, pouzite);
        zmeny.save(new ZaznamZmeny(k1, horvathova, dnes.minusDays(6).atTime(10, 12), "VŠP",
                Format.cislo(k1.getVsp() + 0.25), Format.cislo(k1.getVsp()),
                "Oprava podľa aktuálneho výpisu z AIS po opravnom termíne skúšky."));
        Ziadost k2 = dalsia(ostatne, pouzite);
        k2.setBonusZdravotny(true);
        zmeny.save(new ZaznamZmeny(k2, kovac, dnes.minusDays(4).atTime(13, 5), "Bonus za zdravotný stav", "Nie", "Áno",
                "Študent doložil potvrdenie poradenského centra pre študentov so špecifickými potrebami."));
        Ziadost k3 = dalsia(ostatne, pouzite);
        zmeny.save(new ZaznamZmeny(k3, kovac, dnes.minusDays(2).atTime(9, 40), "Študijný program",
                k3.getProgram().equals("Manažment") ? "Marketingový manažment" : "Manažment", k3.getProgram(),
                "Pri podaní bol zvolený nesprávny program, opravené podľa AIS."));
        poradie.prepocitaj(o);

        // Ručne nastavené poradie (S.09c)
        Ziadost rucna = list.stream().sorted(Comparator.comparing(Ziadost::getPoradie))
                .filter(z -> !pouzite.contains(z) && z.getPoradie() >= 18).findFirst().orElseThrow();
        pouzite.add(rucna);
        zmeny.save(new ZaznamZmeny(rucna, kovac, dnes.minusDays(3).atTime(11, 20), "Poradie",
                "automatické (" + rucna.getPoradie() + ".)", "ručné (6.)",
                "Rozhodnutie prorektora pre študentské záležitosti – reprezentant univerzity vo vrcholovom športe (č. j. 145/2026)."));
        rucna.setRucnePoradie(6);
        poradie.prepocitaj(o);

        // Rozhodnutia (S.09d): najlepšie žiadosti prijaté, najhoršie zamietnuté, ostatné čakajú
        Set<Ziadost> bezRozhodnutia = new HashSet<>(dnesne);
        bezRozhodnutia.add(s1);
        bezRozhodnutia.add(s3);
        List<Ziadost> podlaPoradia = list.stream().sorted(Comparator.comparing(Ziadost::getPoradie))
                .filter(z -> !bezRozhodnutia.contains(z)).toList();
        for (int i = 0; i < 8; i++) {
            rozhodni(podlaPoradia.get(i), StavZiadosti.PRIJATA, dnes.minusDays(2 + i).atTime(10, 15 + i),
                    i % 2 == 0 ? kovac : horvathova);
        }
        List<Ziadost> zamietnute = new ArrayList<>(podlaPoradia.subList(podlaPoradia.size() - 8, podlaPoradia.size()));
        Collections.reverse(zamietnute);
        for (int i = 0; i < zamietnute.size(); i++) {
            rozhodni(zamietnute.get(i), StavZiadosti.ZAMIETNUTA, dnes.minusDays(3 + i).atTime(11, 5 + i), kovac);
        }
        rozhodni(s3, StavZiadosti.ZAMIETNUTA, dnes.minusDays(3).atTime(10, 30), kovac);

        // Odvolania (S.06, UC.06): po lehote, nevybavené, potvrdené a zmenené
        Ziadost a = zamietnute.get(0);
        rozhodni(a, StavZiadosti.ZAMIETNUTA, dnes.minusDays(25).atTime(10, 0), kovac);
        odvolanie(a, dovodyOdvolania.get(0), null, dnes.minusDays(24).atTime(16, 20), null, null, null);
        Ziadost b = zamietnute.get(1);
        rozhodni(b, StavZiadosti.ZAMIETNUTA, dnes.minusDays(8).atTime(9, 45), kovac);
        odvolanie(b, null, "Počas leta som úspešne absolvoval opravný termín z Matematiky II, "
                + "VŠP v AIS by mal byť po oprave nižší. Prosím o prepočítanie bodov.",
                dnes.minusDays(6).atTime(18, 5), null, null, null);
        Ziadost c = zamietnute.get(2);
        rozhodni(c, StavZiadosti.ZAMIETNUTA, dnes.minusDays(12).atTime(10, 50), horvathova);
        odvolanie(c, dovodyOdvolania.get(2), null, dnes.minusDays(10).atTime(9, 30),
                VysledokOdvolania.POTVRDENE, dnes.minusDays(4).atTime(14, 0), horvathova);
        Ziadost d = zamietnute.get(3);
        rozhodni(d, StavZiadosti.ZAMIETNUTA, dnes.minusDays(15).atTime(13, 10), kovac);
        odvolanie(d, dovodyOdvolania.get(1), null, dnes.minusDays(13).atTime(12, 45),
                VysledokOdvolania.ZMENENE, dnes.minusDays(5).atTime(10, 10), kovac);

        // Denné poradie o polnoci za posledných 8 dní (S.05) – z žiadostí podaných pred danou polnocou
        for (int k = 7; k >= 0; k--) {
            LocalDate datum = dnes.minusDays(k);
            LocalDateTime polnoc = datum.atStartOfDay();
            List<Ziadost> stav = new ArrayList<>(list.stream().filter(z -> z.getPodana().isBefore(polnoc)).toList());
            PoradieService.zorad(stav);
            for (int i = 0; i < stav.size(); i++) {
                dennePoradie.save(new DennePoradie(stav.get(i), datum, i + 1));
            }
        }
    }

    private Ziadost ziadost(Student s, AisStudent a, ObdobiePodavania o, int rocnik, Double vsp, LocalDateTime podana) {
        Ziadost z = new Ziadost();
        z.setStudent(s);
        z.setObdobie(o);
        z.setMeno(a.meno());
        z.setPriezvisko(a.priezvisko());
        z.setRodneCislo(rodneCislo(a));
        z.setVzdialenostKm(vzdialenost(a));
        z.setProgram(a.program());
        z.setRocnik(rocnik);
        z.setVsp(vsp);
        z.setBonusSocialny(rnd.nextInt(100) < 18);
        z.setBonusZdravotny(rnd.nextInt(100) < 8);
        z.setStav(StavZiadosti.PODANA);
        z.setPodana(podana);
        z.setBody(BodovaTabulka.body(z));
        vsetky.add(z);
        return ziadosti.save(z);
    }

    private void rozhodni(Ziadost z, StavZiadosti stav, LocalDateTime cas, Administrator admin) {
        z.setStav(stav);
        z.setRozhodnuta(cas);
        z.setRozhodol(admin);
    }

    private void odvolanie(Ziadost z, DovodOdvolania dovod, String text, LocalDateTime podane,
                           VysledokOdvolania vysledok, LocalDateTime vybavene, Administrator admin) {
        Odvolanie o = new Odvolanie();
        o.setZiadost(z);
        o.setDovod(dovod);
        o.setVlastnyText(text);
        o.setPodane(podane);
        o.setStav(vysledok == null ? StavOdvolania.PREHODNOCUJE_SA : StavOdvolania.VYBAVENE);
        o.setVysledok(vysledok);
        o.setVybavene(vybavene);
        o.setPrehodnotil(admin);
        odvolania.save(o);
        z.setOdvolanie(o);
        if (vysledok == VysledokOdvolania.ZMENENE) {
            z.setStav(opak(z.getStav()));
        }
    }

    // Notifikácie ku každej zmene stavu žiadosti a odvolania (S.07)
    private void notifikuj(Ziadost z) {
        String rok = z.getObdobie().getAkademickyRok();
        notifikacie.odosli(z, "Vaša žiadosť o ubytovanie na akademický rok " + rok + " bola podaná.", z.getPodana());
        if (z.getRozhodnuta() == null) {
            return;
        }
        Odvolanie o = z.getOdvolanie();
        StavZiadosti povodny = o != null && o.getVysledok() == VysledokOdvolania.ZMENENE ? opak(z.getStav()) : z.getStav();
        notifikacie.odosli(z, "Rozhodnutie o vašej žiadosti na rok " + rok + ": " + povodny.getNazov() + ".", z.getRozhodnuta());
        if (o != null) {
            notifikacie.odosli(z, "Vaše odvolanie bolo prijaté. Stav: Prehodnocuje sa.", o.getPodane());
            if (o.getVybavene() != null) {
                notifikacie.odosli(z, "Vaše odvolanie bolo vybavené: " + o.getVysledok().getNazov()
                        + ". Stav žiadosti: " + z.getStav().getNazov() + ".", o.getVybavene());
            }
        }
    }

    private static StavZiadosti opak(StavZiadosti s) {
        return s == StavZiadosti.PRIJATA ? StavZiadosti.ZAMIETNUTA : StavZiadosti.PRIJATA;
    }

    private static Ziadost dalsia(List<Ziadost> kandidati, Set<Ziadost> pouzite) {
        Ziadost z = kandidati.stream().filter(k -> !pouzite.contains(k)).findFirst().orElseThrow();
        pouzite.add(z);
        return z;
    }

    // Vzdialenosť od trvalého bydliska (rovnaká vo všetkých rokoch): pätina študentov je z okolia Bratislavy
    private int vzdialenost(AisStudent a) {
        return vzdialenosti.computeIfAbsent(a.login(), k -> switch (k) {
            case "student1" -> 64;
            case "student3" -> 12;
            default -> rnd.nextInt(100) < 20 ? 3 + rnd.nextInt(40) : 45 + rnd.nextInt(420);
        });
    }

    // 10-ciferné rodné číslo deliteľné 11; u žien +50 k mesiacu
    private String rodneCislo(AisStudent a) {
        return rodneCisla.computeIfAbsent(a.login(), k -> {
            boolean zena = a.priezvisko().endsWith("á");
            while (true) {
                long zaklad = Long.parseLong(String.format("%02d%02d%02d%03d", 1 + rnd.nextInt(6),
                        1 + rnd.nextInt(12) + (zena ? 50 : 0), 1 + rnd.nextInt(28), rnd.nextInt(1000)));
                long kontrola = (11 - (zaklad * 10) % 11) % 11;
                if (kontrola < 10) {
                    return String.format("%09d%d", zaklad, kontrola);
                }
            }
        });
    }

    private List<AisStudent> nacitajAis() {
        for (int pokus = 0; pokus < 30; pokus++) {
            try {
                return ais.vsetci();
            } catch (RuntimeException e) {
                log.info("Čakám na AIS ({}/30)…", pokus + 1);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return List.of();
                }
            }
        }
        return List.of();
    }

    private static String akRok(int rok) {
        return rok + "/" + (rok + 1);
    }

    private static double zaokruhli(double x) {
        return Math.round(x * 100) / 100.0;
    }
}
