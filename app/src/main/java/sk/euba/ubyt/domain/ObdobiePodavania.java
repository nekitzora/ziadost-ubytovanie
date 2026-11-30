package sk.euba.ubyt.domain;

import java.time.LocalDate;

import jakarta.persistence.Entity;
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
public class ObdobiePodavania {

    @Id
    @GeneratedValue
    private Long id;
    private String akademickyRok;
    private LocalDate zaciatok;
    private LocalDate koniec;

    @ManyToOne
    private Administrator nastavil;

    public ObdobiePodavania(String akademickyRok, LocalDate zaciatok, LocalDate koniec, Administrator nastavil) {
        this.akademickyRok = akademickyRok;
        this.zaciatok = zaciatok;
        this.koniec = koniec;
        this.nastavil = nastavil;
    }

    public boolean isOtvorene() {
        LocalDate dnes = LocalDate.now();
        return !dnes.isBefore(zaciatok) && !dnes.isAfter(koniec);
    }
}
