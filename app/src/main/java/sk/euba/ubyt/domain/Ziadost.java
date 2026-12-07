package sk.euba.ubyt.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// E.06: najviac jedna žiadosť študenta v jednom období (akademickom roku)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"login_studenta", "id_obdobia"}))
@Getter
@Setter
@NoArgsConstructor
public class Ziadost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ziadosti")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "login_studenta")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_obdobia")
    private ObdobiePodavania obdobie;

    private String meno;
    private String priezvisko;
    private String rodneCislo;
    @Column(name = "studijny_program")
    private String program;
    private int rocnik;
    private Double vsp;             // NULL u študenta 1. ročníka bez VŠP (UC.03 A2)
    private int vzdialenostKm;      // vzdialenosť od trvalého bydliska v celých km
    private boolean bonusSocialny;
    private boolean bonusZdravotny;

    private double body;
    private Integer poradie;
    private Integer rucnePoradie;   // S.09c: má prednosť pred vypočítaným poradím

    private StavZiadosti stav;
    @Column(name = "datum_podania")
    private LocalDateTime podana;
    @Column(name = "datum_rozhodnutia")
    private LocalDateTime rozhodnuta;

    @ManyToOne
    @JoinColumn(name = "login_administratora")
    private Administrator rozhodol;

    @OneToOne(mappedBy = "ziadost")
    private Odvolanie odvolanie;

    public double getBodyZaProspech() {
        return BodovaTabulka.zaProspech(vsp);
    }

    public double getBodyZaVzdialenost() {
        return BodovaTabulka.zaVzdialenost(vzdialenostKm);
    }

    public String getVysledok() {
        return stav == StavZiadosti.PODANA ? "Bez rozhodnutia" : stav.getNazov();
    }

    public LocalDate getLehotaOdvolania() {
        return rozhodnuta == null ? null : rozhodnuta.toLocalDate().plusDays(Lehoty.ODVOLANIE_KALENDARNE_DNI);
    }

    public boolean isMozeOdvolat() {
        return rozhodnuta != null && stav != StavZiadosti.PODANA && odvolanie == null
                && !LocalDate.now().isAfter(getLehotaOdvolania());
    }
}
