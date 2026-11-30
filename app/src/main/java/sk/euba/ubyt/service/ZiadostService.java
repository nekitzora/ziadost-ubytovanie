package sk.euba.ubyt.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AisClient.AisStudent;

@Service
@RequiredArgsConstructor
public class ZiadostService {

    private final ZiadostRepository ziadosti;
    private final PoradieService poradie;
    private final NotifikaciaService notifikacie;

    public static String normalizujRodneCislo(String rc) {
        return rc == null ? "" : rc.replace("/", "").replace(" ", "").trim();
    }

    // Vzdialenosť ako celé nezáporné číslo, inak null
    public static Integer vzdialenost(String km) {
        String s = km == null ? "" : km.trim();
        return s.matches("[0-9]{1,5}") ? Integer.valueOf(s) : null;
    }

    // S.03: kontroly (a) – (e)
    public List<String> validuj(ZiadostForm f, Student student, ObdobiePodavania obdobie, List<String> programyAis) {
        List<String> chyby = new ArrayList<>();
        String rc = normalizujRodneCislo(f.getRodneCislo());
        if (prazdne(f.getMeno()) || prazdne(f.getPriezvisko()) || rc.isEmpty() || prazdne(f.getProgram())
                || prazdne(f.getVzdialenostKm()) || f.getBonusSocialny() == null || f.getBonusZdravotny() == null) {
            chyby.add("(a) Chýba niektorý povinný údaj – vyplňte všetky polia a pri oboch bonusoch zvoľte áno alebo nie.");
        }
        if (!rc.isEmpty() && (!rc.matches("[0-9]{10}") || Long.parseLong(rc) % 11 != 0)) {
            chyby.add("(b) Rodné číslo musí byť 10-ciferné číslo deliteľné 11.");
        }
        if (!prazdne(f.getProgram()) && !programyAis.contains(f.getProgram())) {
            chyby.add("(c) Študijný program nie je v zozname programov v AIS.");
        }
        if (ziadosti.findByStudentAndObdobie(student, obdobie).isPresent()) {
            chyby.add("(d) V akademickom roku " + obdobie.getAkademickyRok() + " už máte podanú žiadosť.");
        }
        if (!prazdne(f.getVzdialenostKm()) && vzdialenost(f.getVzdialenostKm()) == null) {
            chyby.add("(e) Vzdialenosť od trvalého bydliska musí byť celé nezáporné číslo (v km).");
        }
        return chyby;
    }

    @Transactional
    public Ziadost podaj(Student student, ObdobiePodavania obdobie, ZiadostForm f, AisStudent ais) {
        Ziadost z = new Ziadost();
        z.setStudent(student);
        z.setObdobie(obdobie);
        z.setMeno(f.getMeno().trim());
        z.setPriezvisko(f.getPriezvisko().trim());
        z.setRodneCislo(normalizujRodneCislo(f.getRodneCislo()));
        z.setProgram(f.getProgram());
        z.setVzdialenostKm(vzdialenost(f.getVzdialenostKm()));
        z.setBonusSocialny(f.getBonusSocialny());
        z.setBonusZdravotny(f.getBonusZdravotny());
        // S.02: ročník a VŠP doplní systém z AIS
        z.setRocnik(ais.rocnik());
        z.setVsp(ais.vsp());
        z.setStav(StavZiadosti.PODANA);
        z.setPodana(LocalDateTime.now());
        ziadosti.save(z);
        poradie.prepocitaj(obdobie);
        notifikacie.odosli(z, "Vaša žiadosť o ubytovanie na akademický rok " + obdobie.getAkademickyRok()
                + " bola podaná. Aktuálne poradie: " + z.getPoradie() + ".", z.getPodana());
        return z;
    }

    private static boolean prazdne(String s) {
        return s == null || s.isBlank();
    }
}
