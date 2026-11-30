package sk.euba.ubyt.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.BodovaTabulka;
import sk.euba.ubyt.domain.DennePoradie;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DennePoradieRepository;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.ZiadostRepository;

@Service
@RequiredArgsConstructor
public class PoradieService {

    private final ZiadostRepository ziadosti;
    private final ObdobieRepository obdobia;
    private final DennePoradieRepository dennePoradie;

    // S.04: prepočet bodov a poradia všetkých žiadostí obdobia
    @Transactional
    public void prepocitaj(ObdobiePodavania obdobie) {
        List<Ziadost> list = new ArrayList<>(ziadosti.findByObdobie(obdobie));
        list.forEach(z -> z.setBody(BodovaTabulka.body(z)));
        zorad(list);
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setPoradie(i + 1);
        }
    }

    // Body zostupne, pri rovnosti skôr podaná; ručne nastavené poradie má prednosť (S.09c)
    public static void zorad(List<Ziadost> list) {
        list.sort(Comparator.comparingDouble(Ziadost::getBody).reversed().thenComparing(Ziadost::getPodana));
        List<Ziadost> rucne = list.stream()
                .filter(z -> z.getRucnePoradie() != null)
                .sorted(Comparator.comparing(Ziadost::getRucnePoradie))
                .toList();
        list.removeAll(rucne);
        for (Ziadost z : rucne) {
            list.add(Math.min(z.getRucnePoradie() - 1, list.size()), z);
        }
    }

    @Transactional
    public void zaznamenajDenne(ObdobiePodavania obdobie, LocalDate datum) {
        for (Ziadost z : ziadosti.findByObdobie(obdobie)) {
            DennePoradie d = dennePoradie.findByZiadostAndDatum(z, datum)
                    .orElseGet(() -> new DennePoradie(z, datum, z.getPoradie()));
            d.setPoradie(z.getPoradie());
            dennePoradie.save(d);
        }
    }

    // S.05: poradie sa zaznamenáva raz denne o polnoci
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void polnoc() {
        obdobia.findFirstByOrderByZaciatokDesc().ifPresent(o -> zaznamenajDenne(o, LocalDate.now()));
    }

    // Kladné číslo = zlepšenie o toľko miest oproti záznamu z polnoci
    public Integer zmena(Ziadost z) {
        return dennePoradie.findFirstByZiadostAndDatumLessThanEqualOrderByDatumDesc(z, LocalDate.now())
                .map(d -> d.getPoradie() - z.getPoradie())
                .orElse(null);
    }
}
