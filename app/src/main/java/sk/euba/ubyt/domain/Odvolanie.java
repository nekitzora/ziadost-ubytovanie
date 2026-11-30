package sk.euba.ubyt.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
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
    @GeneratedValue
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(unique = true)
    private Ziadost ziadost;

    @ManyToOne
    private DovodOdvolania dovod;

    @Column(length = 1000)
    private String vlastnyText;

    @Enumerated(EnumType.STRING)
    private StavOdvolania stav;

    @Enumerated(EnumType.STRING)
    private VysledokOdvolania vysledok;

    private LocalDateTime podane;
    private LocalDateTime vybavene;

    @ManyToOne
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
