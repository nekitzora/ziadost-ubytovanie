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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Odvolanie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_odvolania")
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_ziadosti", unique = true)
    private Ziadost ziadost;

    @ManyToOne
    @JoinColumn(name = "id_dovodu")
    private DovodOdvolania dovod;

    @Column(name = "vlastny_dovod", length = 1000)
    private String vlastnyText;

    private StavOdvolania stav;

    private VysledokOdvolania vysledok;

    @Column(name = "datum_podania")
    private LocalDateTime podane;
    @Column(name = "datum_vybavenia")
    private LocalDateTime vybavene;

    @ManyToOne
    @JoinColumn(name = "login_administratora")
    private Administrator prehodnotil;

    public String getDovodText() {
        return dovod != null ? dovod.getText() : vlastnyText;
    }

    public LocalDate getLehotaVybavenia() {
        return Lehoty.plusPracovneDni(podane.toLocalDate(), Lehoty.VYBAVENIE_PRACOVNE_DNI);
    }

    public boolean isPoLehote() {
        return stav == StavOdvolania.PREHODNOCUJE_SA && LocalDate.now().isAfter(getLehotaVybavenia());
    }
}
