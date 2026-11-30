package sk.euba.ubyt.service;

import lombok.Data;

@Data
public class ZiadostForm {
    private String meno;
    private String priezvisko;
    private String rodneCislo;
    private String program;
    private String vzdialenostKm;     // text, aby sa dala nahlásiť chyba (e) namiesto chyby pri bindovaní
    private Boolean bonusSocialny;    // null = študent nevybral áno ani nie
    private Boolean bonusZdravotny;
}
