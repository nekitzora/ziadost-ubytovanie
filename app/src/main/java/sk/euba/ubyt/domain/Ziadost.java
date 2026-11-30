package sk.euba.ubyt.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// E.06: najviac jedna žiadosť študenta v jednom období (akademickom roku)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"student_login", "obdobie_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Ziadost {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Student student;

    @ManyToOne(optional = false)
    private ObdobiePodavania obdobie;

    private String meno;
    private String priezvisko;
    private String rodneCislo;
    private String program;
    private int rocnik;
    private double vsp;
    private int vzdialenostKm;      // vzdialenosť od trvalého bydliska v celých km
    private boolean bonusSocialny;
    private boolean bonusZdravotny;

    private double body;
    private Integer poradie;
    private Integer rucnePoradie;   // S.09c: má prednosť pred vypočítaným poradím

    @Enumerated(EnumType.STRING)
    private StavZiadosti stav;
    private LocalDateTime podana;
    private LocalDateTime rozhodnuta;

    @ManyToOne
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
