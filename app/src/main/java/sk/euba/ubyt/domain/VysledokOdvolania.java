package sk.euba.ubyt.domain;

public enum VysledokOdvolania {
    POTVRDENE("Pôvodné rozhodnutie potvrdené", "Potvrdené"),
    ZMENENE("Rozhodnutie zmenené", "Zmenené");

    private final String nazov;
    private final String db;   // hodnota v databáze (dátový slovník)

    VysledokOdvolania(String nazov, String db) {
        this.nazov = nazov;
        this.db = db;
    }

    public String getNazov() { return nazov; }
    public String getDb() { return db; }
}
