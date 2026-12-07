package sk.euba.ubyt.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Poradie žiadosti zaznamenané raz denne o polnoci (S.05)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"id_ziadosti", "datum"}))
@Getter
@Setter
@NoArgsConstructor
public class DennePoradie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_zaznamu")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_ziadosti")
    private Ziadost ziadost;

    private LocalDate datum;
    private int poradie;

    public DennePoradie(Ziadost ziadost, LocalDate datum, int poradie) {
        this.ziadost = ziadost;
        this.datum = datum;
        this.poradie = poradie;
    }
}
