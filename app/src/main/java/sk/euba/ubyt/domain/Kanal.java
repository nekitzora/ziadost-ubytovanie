package sk.euba.ubyt.domain;

import java.util.List;

public enum Kanal {
    EMAIL("E-mail", "bi-envelope"),
    PUSH("Push notifikácia", "bi-phone-vibrate"),
    OBA("E-mail aj push", "bi-broadcast");

    private final String nazov;
    private final String ikona;

    Kanal(String nazov, String ikona) {
        this.nazov = nazov;
        this.ikona = ikona;
    }

    public String getNazov() { return nazov; }
    public String getIkona() { return ikona; }

    // Kanály, ktorými sa správa reálne odošle (OBA = e-mail aj push)
    public List<Kanal> getKanaly() {
        return this == OBA ? List.of(EMAIL, PUSH) : List.of(this);
    }
}
