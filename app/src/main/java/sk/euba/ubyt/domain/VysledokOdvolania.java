package sk.euba.ubyt.domain;

public enum VysledokOdvolania {
    POTVRDENE("Pôvodné rozhodnutie potvrdené"),
    ZMENENE("Rozhodnutie zmenené");

    private final String nazov;

    VysledokOdvolania(String nazov) { this.nazov = nazov; }

    public String getNazov() { return nazov; }
}
