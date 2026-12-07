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
public class Student {

    @Id
    @Column(name = "login_studenta")
    private String login;
    private String meno;
    private String priezvisko;
    private String email;

    @Column(name = "kanal_notifikacii")
    private Kanal kanal;   // null = študent si kanál nenastavil

    public Student(String login, String meno, String priezvisko, String email) {
        this.login = login;
        this.meno = meno;
        this.priezvisko = priezvisko;
        this.email = email;
    }

    // S.07: kým si študent kanál nenastaví, použije sa e-mail
    public Kanal getEfektivnyKanal() {
        return kanal == null ? Kanal.EMAIL : kanal;
    }

    public String getCeleMeno() {
        return meno + " " + priezvisko;
    }
}
