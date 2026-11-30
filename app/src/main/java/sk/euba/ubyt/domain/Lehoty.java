package sk.euba.ubyt.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;

public final class Lehoty {

    public static final int ODVOLANIE_KALENDARNE_DNI = 10;   // S.06
    public static final int VYBAVENIE_PRACOVNE_DNI = 15;     // E.08

    private Lehoty() {}

    public static LocalDate plusPracovneDni(LocalDate od, int dni) {
        LocalDate d = od;
        int pocet = 0;
        while (pocet < dni) {
            d = d.plusDays(1);
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                pocet++;
            }
        }
        return d;
    }
}
