package sk.euba.ubyt.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// S.09: kto, kedy, pôvodná hodnota, nová hodnota, dôvod
@Entity
@Getter
@Setter
@NoArgsConstructor
public class ZaznamZmeny {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Ziadost ziadost;

    @ManyToOne(optional = false)
    private Administrator administrator;

    private LocalDateTime cas;
    private String udaj;
    private String povodnaHodnota;
    private String novaHodnota;

    @Column(length = 500)
    private String dovod;

    public ZaznamZmeny(Ziadost ziadost, Administrator administrator, LocalDateTime cas,
                       String udaj, String povodnaHodnota, String novaHodnota, String dovod) {
        this.ziadost = ziadost;
        this.administrator = administrator;
        this.cas = cas;
        this.udaj = udaj;
        this.povodnaHodnota = povodnaHodnota;
        this.novaHodnota = novaHodnota;
        this.dovod = dovod;
    }
}
