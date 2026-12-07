package sk.euba.ubyt.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Administrator {

    @Id
    @Column(name = "login_administratora")
    private String login;
    private String meno;
    private String priezvisko;

    public Administrator(String login, String meno, String priezvisko) {
        this.login = login;
        this.meno = meno;
        this.priezvisko = priezvisko;
    }

    public String getCeleMeno() {
        return meno + " " + priezvisko;
    }
}
