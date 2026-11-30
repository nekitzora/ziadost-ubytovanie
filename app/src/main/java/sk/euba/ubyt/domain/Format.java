package sk.euba.ubyt.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Format {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("d. M. yyyy");

    private Format() {}

    public static String datum(LocalDate d) {
        return d == null ? "" : d.format(DATUM);
    }

    public static String cislo(double x) {
        return String.format(Locale.forLanguageTag("sk"), "%.2f", x);
    }

    public static String anoNie(boolean b) {
        return b ? "Áno" : "Nie";
    }

    // 1 miesto, 2 – 4 miesta, 5 a viac miest
    public static String miesta(int n) {
        n = Math.abs(n);
        return n + (n == 1 ? " miesto" : n <= 4 ? " miesta" : " miest");
    }
}
