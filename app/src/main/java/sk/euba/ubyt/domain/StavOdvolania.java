package sk.euba.ubyt.domain;

public enum StavOdvolania {
    PREHODNOCUJE_SA("Prehodnocuje sa", "prehodnocuje"),
    VYBAVENE("Vybavené", "vybavene");

    private final String nazov;
    private final String css;

    StavOdvolania(String nazov, String css) {
        this.nazov = nazov;
        this.css = css;
    }

    public String getNazov() { return nazov; }
    public String getCss() { return css; }
}
