package sk.euba.ubyt.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Číselník dôvodov odvolania stanovený ubytovacím oddelením
@Entity
@Getter
@Setter
@NoArgsConstructor
public class DovodOdvolania {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dovodu")
    private Long id;
    private String text;

    public DovodOdvolania(String text) {
        this.text = text;
    }
}
