package sk.euba.ubyt.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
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
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Ziadost ziadost;

    @Enumerated(EnumType.STRING)
    private Kanal kanal;

    @Column(length = 500)
    private String text;

    private LocalDateTime cas;

    public Notifikacia(Ziadost ziadost, Kanal kanal, String text, LocalDateTime cas) {
        this.ziadost = ziadost;
        this.kanal = kanal;
        this.text = text;
        this.cas = cas;
    }
}
