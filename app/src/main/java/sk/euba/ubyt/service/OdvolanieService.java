package sk.euba.ubyt.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.Administrator;
import sk.euba.ubyt.domain.DovodOdvolania;
import sk.euba.ubyt.domain.Format;
import sk.euba.ubyt.domain.Odvolanie;
import sk.euba.ubyt.domain.StavOdvolania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.VysledokOdvolania;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DovodOdvolaniaRepository;
import sk.euba.ubyt.repo.OdvolanieRepository;

@Service
@RequiredArgsConstructor
public class OdvolanieService {

    private final OdvolanieRepository odvolania;
    private final DovodOdvolaniaRepository dovody;
    private final NotifikaciaService notifikacie;

    // S.06: najviac 1 odvolanie do 10 kalendárnych dní, dôvod zo zoznamu alebo 10 – 1 000 znakov
    @Transactional
    public Odvolanie podaj(Ziadost z, Long dovodId, String text) {
        if (z.getOdvolanie() != null) {
            throw new IllegalArgumentException("K tomuto rozhodnutiu ste už podali odvolanie. Podať možno najviac jedno.");
        }
        if (z.getRozhodnuta() == null || z.getStav() == StavZiadosti.PODANA) {
            throw new IllegalArgumentException("O vašej žiadosti zatiaľ nebolo rozhodnuté.");
        }
        if (LocalDate.now().isAfter(z.getLehotaOdvolania())) {
            throw new IllegalArgumentException("Lehota na podanie odvolania uplynula " + Format.datum(z.getLehotaOdvolania()) + ".");
        }
        DovodOdvolania dovod = dovodId == null ? null : dovody.findById(dovodId).orElse(null);
        String vlastny = text == null ? "" : text.trim();
        if (dovod == null && (vlastny.length() < 10 || vlastny.length() > 1000)) {
            throw new IllegalArgumentException("Vyberte dôvod zo zoznamu alebo napíšte vlastný dôvod s dĺžkou 10 až 1 000 znakov (zadali ste "
                    + vlastny.length() + ").");
        }
        Odvolanie o = new Odvolanie();
        o.setZiadost(z);
        o.setDovod(dovod);
        o.setVlastnyText(dovod == null ? vlastny : null);
        o.setStav(StavOdvolania.PREHODNOCUJE_SA);
        o.setPodane(LocalDateTime.now());
        odvolania.save(o);
        z.setOdvolanie(o);
        notifikacie.odosli(z, "Vaše odvolanie bolo prijaté. Stav: Prehodnocuje sa. Administrátor rozhodne do "
                + Format.datum(o.getLehotaVybavenia()) + ".", o.getPodane());
        return o;
    }

    // S.09e, UC.06: administrátor rozhodnutie potvrdí alebo zmení
    @Transactional
    public void rozhodni(Odvolanie o, Administrator admin, VysledokOdvolania vysledok) {
        if (o.getStav() == StavOdvolania.VYBAVENE) {
            throw new IllegalArgumentException("Odvolanie už bolo vybavené.");
        }
        o.setStav(StavOdvolania.VYBAVENE);
        o.setVysledok(vysledok);
        o.setVybavene(LocalDateTime.now());
        o.setPrehodnotil(admin);
        Ziadost z = o.getZiadost();
        if (vysledok == VysledokOdvolania.ZMENENE) {
            z.setStav(z.getStav() == StavZiadosti.PRIJATA ? StavZiadosti.ZAMIETNUTA : StavZiadosti.PRIJATA);
        }
        notifikacie.odosli(z, "Vaše odvolanie bolo vybavené: " + vysledok.getNazov() + ". Stav žiadosti: "
                + z.getStav().getNazov() + ".", o.getVybavene());
    }
}
