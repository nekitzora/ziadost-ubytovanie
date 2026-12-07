package sk.euba.ubyt.domain;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
public class ObdobiePodavania {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_obdobia")
    private Long id;
    private String akademickyRok;
    private LocalDateTime zaciatok;
    private LocalDateTime koniec;

    @ManyToOne
    @JoinColumn(name = "login_administratora")
    private Administrator nastavil;

    public ObdobiePodavania(String akademickyRok, LocalDateTime zaciatok, LocalDateTime koniec, Administrator nastavil) {
        this.akademickyRok = akademickyRok;
        this.zaciatok = zaciatok;
        this.koniec = koniec;
        this.nastavil = nastavil;
    }

    public boolean isOtvorene() {
        LocalDateTime teraz = LocalDateTime.now();
        return !teraz.isBefore(zaciatok) && !teraz.isAfter(koniec);
    }

    // hodnoty pre polia <input type="datetime-local">
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    public String getZaciatokInput() { return zaciatok == null ? "" : zaciatok.format(INPUT); }

    public String getKoniecInput() { return koniec == null ? "" : koniec.format(INPUT); }
}
