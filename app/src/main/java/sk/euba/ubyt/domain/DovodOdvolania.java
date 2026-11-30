package sk.euba.ubyt.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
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
    @GeneratedValue
    private Long id;
    private String text;

    public DovodOdvolania(String text) {
        this.text = text;
    }
}
