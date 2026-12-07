package sk.euba.ubyt.web;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.Odvolanie;
import sk.euba.ubyt.domain.StavOdvolania;
import sk.euba.ubyt.domain.StavZiadosti;
import sk.euba.ubyt.domain.VysledokOdvolania;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DennePoradieRepository;
import sk.euba.ubyt.repo.NotifikaciaRepository;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.OdvolanieRepository;
import sk.euba.ubyt.repo.ZaznamZmenyRepository;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AdminService;
import sk.euba.ubyt.service.AisClient;
import sk.euba.ubyt.service.AisClient.AisStudent;
import sk.euba.ubyt.service.OdvolanieService;
import sk.euba.ubyt.service.PoradieService;
import sk.euba.ubyt.service.PouzivatelService;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final PouzivatelService pouzivatelia;
    private final ObdobieRepository obdobia;
    private final ZiadostRepository ziadosti;
    private final OdvolanieRepository odvolania;
    private final ZaznamZmenyRepository zmeny;
    private final NotifikaciaRepository notifikacie;
    private final DennePoradieRepository dennePoradie;
    private final PoradieService poradie;
    private final AdminService adminService;
    private final OdvolanieService odvolanieService;
    private final AisClient ais;

    @GetMapping
    public String prehlad(@RequestParam(defaultValue = "") String stav, @RequestParam(defaultValue = "") String q, Model model) {
        ObdobiePodavania obdobie = aktualneObdobie();
        List<Ziadost> vsetky = obdobie == null ? List.of() : ziadosti.findByObdobieOrderByPoradieAsc(obdobie);
        Map<String, AisStudent> aisMapa = ais.mapa();
        Set<Long> nesulad = vsetky.stream()
                .filter(z -> !adminService.rozdiely(z, aisMapa.get(z.getStudent().getLogin())).isEmpty())
                .map(Ziadost::getId).collect(Collectors.toSet());
        String hladaj = q.trim().toLowerCase();
        List<Ziadost> filtrovane = vsetky.stream()
                .filter(z -> stav.isEmpty() || z.getStav().name().equals(stav))
                .filter(z -> hladaj.isEmpty() || (z.getMeno() + " " + z.getPriezvisko() + " " + z.getStudent().getLogin()
                        + " " + z.getProgram()).toLowerCase().contains(hladaj))
                .toList();
        List<Odvolanie> nevybavene = odvolania.findByStavOrderByPodaneAsc(StavOdvolania.PREHODNOCUJE_SA);

        model.addAttribute("obdobie", obdobie);
        model.addAttribute("ziadosti", filtrovane);
        model.addAttribute("nesulad", nesulad);
        model.addAttribute("stav", stav);
        model.addAttribute("q", q);
        model.addAttribute("pocetVsetky", vsetky.size());
        model.addAttribute("pocetPodane", vsetky.stream().filter(z -> z.getStav() == StavZiadosti.PODANA).count());
        model.addAttribute("pocetPrijate", vsetky.stream().filter(z -> z.getStav() == StavZiadosti.PRIJATA).count());
        model.addAttribute("pocetZamietnute", vsetky.stream().filter(z -> z.getStav() == StavZiadosti.ZAMIETNUTA).count());
        model.addAttribute("pocetOdvolani", nevybavene.size());
        model.addAttribute("pocetPoLehote", nevybavene.stream().filter(Odvolanie::isPoLehote).count());
        return "admin/prehlad";
    }

    @GetMapping("/ziadost/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Ziadost z = najdi(id);
        AisStudent a = ais.student(z.getStudent().getLogin()).orElse(null);
        Integer zmena = poradie.zmena(z);
        model.addAttribute("z", z);
        model.addAttribute("ais", a);
        model.addAttribute("rozdiely", adminService.rozdiely(z, a));
        model.addAttribute("zaznamy", zmeny.findByZiadostOrderByCasDesc(z));
        model.addAttribute("polia", AdminService.POLIA);
        model.addAttribute("programy", ais.programy());
        model.addAttribute("pocet", ziadosti.countByObdobie(z.getObdobie()));
        model.addAttribute("zmena", zmena);
        model.addAttribute("zmenaText", Graf.zmenaText(zmena));
        Graf.pridaj(model, z, dennePoradie.findByZiadostOrderByDatumAsc(z));
        return "admin/ziadost";
    }

    @PostMapping("/ziadost/{id}/oprava")
    public String oprava(@PathVariable Long id, @RequestParam String pole, @RequestParam(defaultValue = "") String hodnota,
                         @RequestParam(defaultValue = "") String dovod, @AuthenticationPrincipal OidcUser user,
                         RedirectAttributes ra) {
        try {
            adminService.oprav(najdi(id), pouzivatelia.administrator(user), pole, hodnota, dovod);
            ra.addFlashAttribute("uspech", "Údaj bol opravený, poradie sa prepočítalo a zmena sa zaznamenala.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
        }
        return "redirect:/admin/ziadost/" + id;
    }

    @PostMapping("/ziadost/{id}/poradie")
    public String rucnePoradie(@PathVariable Long id, @RequestParam(required = false) Integer poradieNove,
                               @RequestParam(defaultValue = "false") boolean zrusit, @RequestParam(defaultValue = "") String dovod,
                               @AuthenticationPrincipal OidcUser user, RedirectAttributes ra) {
        try {
            if (!zrusit && poradieNove == null) {
                throw new IllegalArgumentException("Zadajte nové poradie.");
            }
            adminService.nastavPoradie(najdi(id), pouzivatelia.administrator(user), zrusit ? null : poradieNove, dovod);
            ra.addFlashAttribute("uspech", zrusit ? "Ručné poradie bolo zrušené." : "Ručné poradie bolo nastavené.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
        }
        return "redirect:/admin/ziadost/" + id;
    }

    @PostMapping("/ziadost/{id}/rozhodnutie")
    public String rozhodnutie(@PathVariable Long id, @RequestParam StavZiadosti stav,
                              @AuthenticationPrincipal OidcUser user, RedirectAttributes ra) {
        try {
            adminService.rozhodni(najdi(id), pouzivatelia.administrator(user), stav);
            ra.addFlashAttribute("uspech", "Žiadosť bola označená ako " + stav.getNazov().toLowerCase() + ". Študentovi bola odoslaná notifikácia.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
        }
        return "redirect:/admin/ziadost/" + id;
    }

    @GetMapping("/odvolania")
    public String odvolania(Model model) {
        List<Odvolanie> vsetky = odvolania.findAllByOrderByPodaneDesc();
        model.addAttribute("nevybavene", vsetky.stream().filter(o -> o.getStav() == StavOdvolania.PREHODNOCUJE_SA)
                .sorted((x, y) -> x.getPodane().compareTo(y.getPodane())).toList());
        model.addAttribute("vybavene", vsetky.stream().filter(o -> o.getStav() == StavOdvolania.VYBAVENE).toList());
        return "admin/odvolania";
    }

    @PostMapping("/odvolania/{id}")
    public String rozhodniOdvolanie(@PathVariable Long id, @RequestParam VysledokOdvolania vysledok,
                                    @AuthenticationPrincipal OidcUser user, RedirectAttributes ra) {
        Odvolanie o = odvolania.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try {
            odvolanieService.rozhodni(o, pouzivatelia.administrator(user), vysledok);
            ra.addFlashAttribute("uspech", "Odvolanie bolo vybavené: " + vysledok.getNazov() + ".");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
        }
        return "redirect:/admin/odvolania";
    }

    @GetMapping("/obdobie")
    public String obdobie(Model model) {
        List<ObdobiePodavania> vsetky = obdobia.findAllByOrderByZaciatokDesc();
        model.addAttribute("obdobia", vsetky);
        model.addAttribute("aktualne", vsetky.isEmpty() ? null : vsetky.get(0));
        model.addAttribute("pocty", vsetky.stream().collect(Collectors.toMap(ObdobiePodavania::getId, ziadosti::countByObdobie)));
        return "admin/obdobie";
    }

    @PostMapping("/obdobie")
    public String ulozObdobie(@RequestParam(required = false) Long id, @RequestParam String akademickyRok,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime zaciatok,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime koniec,
                              @AuthenticationPrincipal OidcUser user, RedirectAttributes ra) {
        try {
            adminService.ulozObdobie(id, akademickyRok, zaciatok, koniec, pouzivatelia.administrator(user));
            ra.addFlashAttribute("uspech", "Obdobie podávania bolo uložené.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            ra.addFlashAttribute("chyba", "Obdobie sa prekrýva s iným obdobím alebo pre tento akademický rok už existuje (UC.14 E2).");
        }
        return "redirect:/admin/obdobie";
    }

    @GetMapping("/zmeny")
    public String zmeny(Model model) {
        model.addAttribute("zaznamy", zmeny.findAllByOrderByCasDesc());
        return "admin/zmeny";
    }

    @GetMapping("/notifikacie")
    public String notifikacie(Model model) {
        model.addAttribute("notifikacie", notifikacie.findAllByOrderByCasDesc());
        return "admin/notifikacie";
    }

    // Ručné spustenie polnočného záznamu poradia (na predvedenie S.05)
    @PostMapping("/denne-poradie")
    public String denneZaznam(RedirectAttributes ra) {
        ObdobiePodavania o = aktualneObdobie();
        if (o != null) {
            poradie.zaznamenajDenne(o, LocalDate.now());
            ra.addFlashAttribute("uspech", "Aktuálne poradie bolo zaznamenané ako dnešný denný záznam.");
        }
        return "redirect:/admin";
    }

    private Ziadost najdi(Long id) {
        return ziadosti.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private ObdobiePodavania aktualneObdobie() {
        return obdobia.findFirstByOrderByZaciatokDesc().orElse(null);
    }
}
