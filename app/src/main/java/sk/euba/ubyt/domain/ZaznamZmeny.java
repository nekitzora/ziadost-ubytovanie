package sk.euba.ubyt.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// S.09: kto, kedy, pôvodná hodnota, nová hodnota, dôvod
@Entity
@Table(name = "zaznam_o_zmene")
@Getter
@Setter
@NoArgsConstructor
public class ZaznamZmeny {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_zaznamu")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_ziadosti")
    private Ziadost ziadost;

    @ManyToOne(optional = false)
    @JoinColumn(name = "login_administratora")
    private Administrator administrator;

    @Column(name = "cas_zmeny")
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
