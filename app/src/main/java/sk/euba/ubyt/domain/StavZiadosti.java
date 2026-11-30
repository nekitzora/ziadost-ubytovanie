package sk.euba.ubyt.domain;

public enum StavZiadosti {
    PODANA("Podaná", "podana"),
    PRIJATA("Prijatá", "prijata"),
    ZAMIETNUTA("Zamietnutá", "zamietnuta");

    private final String nazov;
    private final String css;

    StavZiadosti(String nazov, String css) {
        this.nazov = nazov;
        this.css = css;
    }

    public String getNazov() { return nazov; }
    public String getCss() { return css; }
}
