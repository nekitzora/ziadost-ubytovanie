package sk.euba.ubyt.web;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.ui.Model;

import sk.euba.ubyt.domain.DennePoradie;
import sk.euba.ubyt.domain.Format;
import sk.euba.ubyt.domain.Ziadost;

// Údaje pre graf vývoja poradia (denné záznamy + aktuálny stav)
final class Graf {

    private static final DateTimeFormatter DEN = DateTimeFormatter.ofPattern("d. M.");

    private Graf() {}

    static void pridaj(Model model, Ziadost ziadost, List<DennePoradie> zaznamy) {
        List<String> dni = new ArrayList<>();
        List<Integer> hodnoty = new ArrayList<>();
        for (DennePoradie d : zaznamy) {
            dni.add(d.getDatum().format(DEN));
            hodnoty.add(d.getPoradie());
        }
        dni.add("Teraz");
        hodnoty.add(ziadost.getPoradie());
        model.addAttribute("grafDni", dni);
        model.addAttribute("grafPoradie", hodnoty);
    }

    static String zmenaText(Integer zmena) {
        if (zmena == null) {
            return "Prvý denný záznam poradia bude o polnoci";
        }
        if (zmena == 0) {
            return "Bez zmeny oproti predchádzajúcemu dňu";
        }
        return (zmena > 0 ? "Zlepšenie o " : "Zhoršenie o ") + Format.miesta(zmena);
    }
}
