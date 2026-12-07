package sk.euba.ubyt.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Notifikacia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notifikacie")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_ziadosti")
    private Ziadost ziadost;

    private Kanal kanal;

    @Column(name = "obsah", length = 500)
    private String text;

    @Column(name = "cas_odoslania")
    private LocalDateTime cas;

    // UC.09 E1: výsledok odoslania (stĺpec vysledok)
    private VysledokNotifikacie vysledok = VysledokNotifikacie.ODOSLANA;

    public Notifikacia(Ziadost ziadost, Kanal kanal, String text, LocalDateTime cas) {
        this.ziadost = ziadost;
        this.kanal = kanal;
        this.text = text;
        this.cas = cas;
    }
}
