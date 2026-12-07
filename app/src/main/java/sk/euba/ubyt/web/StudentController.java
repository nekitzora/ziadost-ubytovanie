package sk.euba.ubyt.web;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.BodovaTabulka;
import sk.euba.ubyt.domain.Kanal;
import sk.euba.ubyt.domain.ObdobiePodavania;
import sk.euba.ubyt.domain.Student;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.DennePoradieRepository;
import sk.euba.ubyt.repo.DovodOdvolaniaRepository;
import sk.euba.ubyt.repo.NotifikaciaRepository;
import sk.euba.ubyt.repo.ObdobieRepository;
import sk.euba.ubyt.repo.StudentRepository;
import sk.euba.ubyt.repo.ZiadostRepository;
import sk.euba.ubyt.service.AisClient;
import sk.euba.ubyt.service.AisClient.AisStudent;
import sk.euba.ubyt.service.OdvolanieService;
import sk.euba.ubyt.service.PoradieService;
import sk.euba.ubyt.service.PouzivatelService;
import sk.euba.ubyt.service.ZiadostForm;
import sk.euba.ubyt.service.ZiadostService;

// Študent vidí iba vlastnú žiadosť, odvolanie a nastavenia – žiadne ID v URL (S.01)
@Controller
@RequestMapping("/student")
@RequiredArgsConstructor
public class StudentController {

    private final PouzivatelService pouzivatelia;
    private final ObdobieRepository obdobia;
    private final ZiadostRepository ziadosti;
    private final DennePoradieRepository dennePoradie;
    private final DovodOdvolaniaRepository dovody;
    private final NotifikaciaRepository notifikacie;
    private final StudentRepository studenti;
    private final PoradieService poradie;
    private final ZiadostService ziadostService;
    private final OdvolanieService odvolanieService;
    private final AisClient ais;

    @GetMapping
    public String prehlad(@AuthenticationPrincipal OidcUser user, Model model) {
        Student student = pouzivatelia.student(user);
        ObdobiePodavania obdobie = aktualneObdobie();
        model.addAttribute("student", student);
        model.addAttribute("obdobie", obdobie);
        model.addAttribute("ais", ais.student(student.getLogin()).orElse(null));
        model.addAttribute("notifikacie", notifikacie.findByZiadost_StudentOrderByCasDesc(student).stream().limit(4).toList());

        Ziadost ziadost = aktualnaZiadost(student, obdobie);
        model.addAttribute("ziadost", ziadost);
        if (ziadost != null) {
            List<Ziadost> vsetky = ziadosti.findByObdobieOrderByPoradieAsc(obdobie);
            int index = ziadost.getPoradie() - 1;
            Integer zmena = poradie.zmena(ziadost);
            model.addAttribute("pocet", vsetky.size());
            model.addAttribute("zmena", zmena);
            model.addAttribute("zmenaText", Graf.zmenaText(zmena));
            model.addAttribute("percento", (int) Math.ceil(100.0 * ziadost.getPoradie() / vsetky.size()));
            model.addAttribute("okolie", vsetky.subList(Math.max(0, index - 3), Math.min(vsetky.size(), index + 4)));
            Graf.pridaj(model, ziadost, dennePoradie.findByZiadostOrderByDatumAsc(ziadost));
        }
        return "student/prehlad";
    }

    @GetMapping("/ziadost")
    public String formular(@AuthenticationPrincipal OidcUser user, Model model) {
        Student student = pouzivatelia.student(user);
        ObdobiePodavania obdobie = aktualneObdobie();
        if (aktualnaZiadost(student, obdobie) != null) {
            return "redirect:/student";
        }
        ZiadostForm form = new ZiadostForm();
        form.setMeno(student.getMeno());
        form.setPriezvisko(student.getPriezvisko());
        ais.student(student.getLogin()).ifPresent(a -> form.setProgram(a.program()));
        return zobrazFormular(model, student, obdobie, form, List.of());
    }

    @PostMapping("/ziadost")
    public String podaj(@AuthenticationPrincipal OidcUser user, @ModelAttribute("form") ZiadostForm form,
                        Model model, RedirectAttributes ra) {
        Student student = pouzivatelia.student(user);
        ObdobiePodavania obdobie = aktualneObdobie();
        if (obdobie == null || !obdobie.isOtvorene()) {
            return zobrazFormular(model, student, obdobie, form,
                    List.of("Žiadosť nie je možné podať mimo obdobia podávania žiadostí."));
        }
        AisStudent aisStudent = ais.student(student.getLogin()).orElse(null);
        if (aisStudent == null) {
            return zobrazFormular(model, student, obdobie, form,
                    List.of("AIS o vás nemá údaje, žiadosť preto nie je možné podať."));
        }
        List<String> chyby = ziadostService.validuj(form, student, obdobie, ais.programy());
        if (!chyby.isEmpty()) {
            return zobrazFormular(model, student, obdobie, form, chyby);
        }
        ziadostService.podaj(student, obdobie, form, aisStudent);
        ra.addFlashAttribute("uspech", "Žiadosť bola podaná. Body a poradie sa vypočítali automaticky.");
        return "redirect:/student";
    }

    private String zobrazFormular(Model model, Student student, ObdobiePodavania obdobie, ZiadostForm form, List<String> chyby) {
        AisStudent a = ais.student(student.getLogin()).orElse(null);
        model.addAttribute("form", form);
        model.addAttribute("chyby", chyby);
        model.addAttribute("obdobie", obdobie);
        model.addAttribute("ais", a);
        model.addAttribute("programy", ais.programy());
        model.addAttribute("zaProspech", a == null ? 0 : BodovaTabulka.zaProspech(a.vsp()));
        return "student/ziadost";
    }

    @GetMapping("/odvolanie")
    public String odvolanie(@AuthenticationPrincipal OidcUser user, Model model) {
        Student student = pouzivatelia.student(user);
        model.addAttribute("ziadost", aktualnaZiadost(student, aktualneObdobie()));
        model.addAttribute("dovody", dovody.findAll());
        return "student/odvolanie";
    }

    @PostMapping("/odvolanie")
    public String podajOdvolanie(@AuthenticationPrincipal OidcUser user,
                                 @RequestParam(required = false) String dovodId,
                                 @RequestParam(required = false) String text,
                                 RedirectAttributes ra) {
        Ziadost z = aktualnaZiadost(pouzivatelia.student(user), aktualneObdobie());
        if (z == null) {
            return "redirect:/student/odvolanie";
        }
        try {
            odvolanieService.podaj(z, dovodId == null || dovodId.isBlank() ? null : Long.valueOf(dovodId), text);
            ra.addFlashAttribute("uspech", "Odvolanie bolo podané a prehodnocuje sa.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("chyba", e.getMessage());
            ra.addFlashAttribute("text", text);
        }
        return "redirect:/student/odvolanie";
    }

    // S.08: filtre podľa dátumu podania a výsledku, zoradenie vzostupne aj zostupne
    @GetMapping("/historia")
    public String historia(@AuthenticationPrincipal OidcUser user,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate od,
                           @RequestParam(name = "do", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doDna,
                           @RequestParam(defaultValue = "") String vysledok,
                           @RequestParam(defaultValue = "desc") String zoradenie,
                           Model model) {
        Student student = pouzivatelia.student(user);
        List<Ziadost> vsetky = ziadosti.findByStudentOrderByPodanaDesc(student);
        Comparator<Ziadost> podlaDatumu = Comparator.comparing(Ziadost::getPodana);
        // TC.27: pri neplatnom rozsahu dátumov sa nepoužije žiadny filter
        boolean neplatny = od != null && doDna != null && od.isAfter(doDna);
        if (neplatny) {
            model.addAttribute("chyba", "Dátum „od“ musí byť skorší alebo rovnaký ako dátum „do“. Filter sa nepoužil.");
        }
        LocalDate odF = neplatny ? null : od;
        LocalDate doF = neplatny ? null : doDna;
        String vysF = neplatny ? "" : vysledok;
        List<Ziadost> zaznamy = vsetky.stream()
                .filter(z -> odF == null || !z.getPodana().toLocalDate().isBefore(odF))
                .filter(z -> doF == null || !z.getPodana().toLocalDate().isAfter(doF))
                .filter(z -> vysF.isEmpty() || z.getStav().name().equals(vysF))
                .sorted("asc".equals(zoradenie) ? podlaDatumu : podlaDatumu.reversed())
                .toList();
        model.addAttribute("zaznamy", zaznamy);
        model.addAttribute("pocetVsetkych", vsetky.size());
        model.addAttribute("od", od);
        model.addAttribute("doDna", doDna);
        model.addAttribute("vysledok", vysledok);
        model.addAttribute("zoradenie", zoradenie);
        return "student/historia";
    }

    @GetMapping("/nastavenia")
    public String nastavenia(@AuthenticationPrincipal OidcUser user, Model model) {
        Student student = pouzivatelia.student(user);
        model.addAttribute("student", student);
        model.addAttribute("kanaly", Kanal.values());
        model.addAttribute("notifikacie", notifikacie.findByZiadost_StudentOrderByCasDesc(student));
        return "student/nastavenia";
    }

    @PostMapping("/nastavenia")
    public String ulozNastavenia(@AuthenticationPrincipal OidcUser user, @RequestParam Kanal kanal, RedirectAttributes ra) {
        Student student = pouzivatelia.student(user);
        student.setKanal(kanal);
        studenti.save(student);
        ra.addFlashAttribute("uspech", "Notifikácie budete dostávať: " + kanal.getNazov() + ".");
        return "redirect:/student/nastavenia";
    }

    private ObdobiePodavania aktualneObdobie() {
        return obdobia.findFirstByOrderByZaciatokDesc().orElse(null);
    }

    private Ziadost aktualnaZiadost(Student student, ObdobiePodavania obdobie) {
        return obdobie == null ? null : ziadosti.findByStudentAndObdobie(student, obdobie).orElse(null);
    }
}
