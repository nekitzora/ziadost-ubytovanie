package sk.euba.ubyt.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.Administrator;
import sk.euba.ubyt.domain.Format;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.ZaznamZmeny;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.ZaznamZmenyRepository;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AisClient.AisStudent;

@Service
@RequiredArgsConstructor
public class AdminService {

    // Údaje žiadosti, ktoré môže administrátor opraviť (S.09b)
    public static final Map<String, String> POLIA = new LinkedHashMap<>();
    static {
        POLIA.put("vsp", "VŠP");
        POLIA.put("vzdialenostKm", "Vzdialenosť od bydliska (km)");
        POLIA.put("rocnik", "Ročník");
        POLIA.put("program", "Študijný program");
        POLIA.put("meno", "Meno");
        POLIA.put("priezvisko", "Priezvisko");
        POLIA.put("bonusSocialny", "Bonus za sociálne zázemie");
        POLIA.put("bonusZdravotny", "Bonus za zdravotný stav");
    }

    private final ZaznamZmenyRepository zmeny;
    private final ObdobieRepository obdobia;
    private final ZiadostRepository ziadosti;
    private final PoradieService poradie;
    private final NotifikaciaService notifikacie;

    // S.09a: údaje žiadosti, ktoré sa líšia od AIS
    public Set<String> rozdiely(Ziadost z, AisStudent ais) {
        Set<String> r = new HashSet<>();
        if (ais == null) {
            return r;
        }
        if (!Objects.equals(z.getMeno(), ais.meno())) r.add("meno");
        if (!Objects.equals(z.getPriezvisko(), ais.priezvisko())) r.add("priezvisko");
        if (!Objects.equals(z.getProgram(), ais.program())) r.add("program");
        if (z.getRocnik() != ais.rocnik()) r.add("rocnik");
        if (!Objects.equals(z.getVsp(), ais.vsp())
                && (z.getVsp() == null || ais.vsp() == null || Math.abs(z.getVsp() - ais.vsp()) > 0.001)) {
            r.add("vsp");
        }
        return r;
    }

    @Transactional
    public void oprav(Ziadost z, Administrator admin, String pole, String hodnota, String dovod) {
        vyzadujDovod(dovod);
        String h = hodnota == null ? "" : hodnota.trim();
        String povodna;
        String nova;
        try {
            switch (pole) {
                case "vsp" -> {
                    double v = Double.parseDouble(h.replace(',', '.'));
                    if (v < 1 || v > 4) throw new IllegalArgumentException("VŠP musí byť v rozsahu 1,00 – 4,00.");
                    povodna = z.getVsp() == null ? "bez VŠP" : Format.cislo(z.getVsp());
                    z.setVsp(Math.round(v * 100) / 100.0);
                    nova = Format.cislo(z.getVsp());
                }
                case "vzdialenostKm" -> {
                    Integer km = ZiadostService.vzdialenost(h);
                    if (km == null) throw new IllegalArgumentException("Vzdialenosť musí byť celé nezáporné číslo (km).");
                    povodna = z.getVzdialenostKm() + " km";
                    z.setVzdialenostKm(km);
                    nova = km + " km";
                }
                case "rocnik" -> {
                    int r = Integer.parseInt(h);
                    if (r < 1 || r > 6) throw new IllegalArgumentException("Ročník musí byť 1 – 6.");
                    povodna = String.valueOf(z.getRocnik());
                    z.setRocnik(r);
                    nova = String.valueOf(r);
                }
                case "program", "meno", "priezvisko" -> {
                    if (h.isEmpty()) throw new IllegalArgumentException("Zadajte novú hodnotu.");
                    povodna = switch (pole) {
                        case "program" -> z.getProgram();
                        case "meno" -> z.getMeno();
                        default -> z.getPriezvisko();
                    };
                    switch (pole) {
                        case "program" -> z.setProgram(h);
                        case "meno" -> z.setMeno(h);
                        default -> z.setPriezvisko(h);
                    }
                    nova = h;
                }
                case "bonusSocialny" -> {
                    povodna = Format.anoNie(z.isBonusSocialny());
                    z.setBonusSocialny("ano".equals(h));
                    nova = Format.anoNie(z.isBonusSocialny());
                }
                case "bonusZdravotny" -> {
                    povodna = Format.anoNie(z.isBonusZdravotny());
                    z.setBonusZdravotny("ano".equals(h));
                    nova = Format.anoNie(z.isBonusZdravotny());
                }
                default -> throw new IllegalArgumentException("Neznámy údaj.");
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Hodnota „" + h + "“ nie je platné číslo.");
        }
        zmeny.save(new ZaznamZmeny(z, admin, LocalDateTime.now(), POLIA.get(pole), povodna, nova, dovod.trim()));
        poradie.prepocitaj(z.getObdobie());
    }

    // S.09c: null = zrušiť ručné poradie
    @Transactional
    public void nastavPoradie(Ziadost z, Administrator admin, Integer nove, String dovod) {
        vyzadujDovod(dovod);
        // TC.25: ručné poradie musí byť v rozsahu 1 až počet žiadostí v období
        long pocet = ziadosti.countByObdobie(z.getObdobie());
        if (nove != null && (nove < 1 || nove > pocet)) {
            throw new IllegalArgumentException("Poradie musí byť v rozsahu 1 až " + pocet + " (počet žiadostí v období).");
        }
        if (nove == null && z.getRucnePoradie() == null) {
            throw new IllegalArgumentException("Žiadosť nemá ručne nastavené poradie.");
        }
        String povodna = z.getRucnePoradie() == null ? "automatické (" + z.getPoradie() + ".)" : "ručné (" + z.getRucnePoradie() + ".)";
        z.setRucnePoradie(nove);
        poradie.prepocitaj(z.getObdobie());
        String nova = nove == null ? "automatické (" + z.getPoradie() + ".)" : "ručné (" + nove + ".)";
        zmeny.save(new ZaznamZmeny(z, admin, LocalDateTime.now(), "Poradie", povodna, nova, dovod.trim()));
    }

    // S.09d: rozhodnutie vždy zadáva administrátor (SW.03)
    @Transactional
    public void rozhodni(Ziadost z, Administrator admin, StavZiadosti stav) {
        if (z.getStav() != StavZiadosti.PODANA) {
            throw new IllegalArgumentException("O žiadosti už bolo rozhodnuté.");
        }
        if (stav == StavZiadosti.PODANA) {
            throw new IllegalArgumentException("Neplatné rozhodnutie.");
        }
        z.setStav(stav);
        z.setRozhodnuta(LocalDateTime.now());
        z.setRozhodol(admin);
        notifikacie.odosli(z, "Rozhodnutie o vašej žiadosti na rok " + z.getObdobie().getAkademickyRok() + ": "
                + stav.getNazov() + ". Odvolať sa môžete do " + Format.datum(z.getLehotaOdvolania()) + ".", z.getRozhodnuta());
    }

    // UC.14
    @Transactional
    public void ulozObdobie(Long id, String akademickyRok, LocalDateTime zaciatok, LocalDateTime koniec, Administrator admin) {
        if (akademickyRok == null || akademickyRok.isBlank() || zaciatok == null || koniec == null) {
            throw new IllegalArgumentException("Vyplňte akademický rok, začiatok aj koniec obdobia.");
        }
        String rok = akademickyRok.trim();
        if (!rok.matches("\\d{4}/\\d{4}")) {
            throw new IllegalArgumentException("Akademický rok zadajte v tvare RRRR/RRRR.");
        }
        // TC.29 krok 1
        if (!zaciatok.isBefore(koniec)) {
            throw new IllegalArgumentException("Začiatok obdobia musí byť skorší ako koniec.");
        }
        // UC.14 E2, TC.29 krok 2: rovnaký akademický rok alebo prekrytie s iným obdobím
        for (ObdobiePodavania ine : obdobia.findAll()) {
            if (ine.getId().equals(id)) {
                continue;
            }
            if (ine.getAkademickyRok().trim().equals(rok)) {
                throw new IllegalArgumentException("Pre akademický rok " + rok + " už je nastavené obdobie podávania.");
            }
            if (!zaciatok.isAfter(ine.getKoniec()) && !koniec.isBefore(ine.getZaciatok())) {
                throw new IllegalArgumentException("Obdobie sa prekrýva s obdobím " + ine.getAkademickyRok()
                        + " (" + ine.getZaciatok().format(DATUM_CAS) + " – " + ine.getKoniec().format(DATUM_CAS) + ").");
            }
        }
        ObdobiePodavania o = id == null ? new ObdobiePodavania() : obdobia.findById(id).orElseThrow();
        o.setAkademickyRok(rok);
        o.setZaciatok(zaciatok);
        o.setKoniec(koniec);
        o.setNastavil(admin);
        obdobia.save(o);
    }

    private static final DateTimeFormatter DATUM_CAS = DateTimeFormatter.ofPattern("d. M. yyyy H:mm");

    private static void vyzadujDovod(String dovod) {
        if (dovod == null || dovod.isBlank()) {
            throw new IllegalArgumentException("Zmena bez dôvodu nie je povolená – uveďte dôvod zmeny.");
        }
    }
}
