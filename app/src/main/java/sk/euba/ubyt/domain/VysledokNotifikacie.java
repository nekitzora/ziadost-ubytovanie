package sk.euba.ubyt.domain;

// UC.09 E1: výsledok odoslania notifikácie
public enum VysledokNotifikacie {
    ODOSLANA("Odoslaná"),
    NEODOSLANA("Neodoslaná");

    private final String nazov;

    VysledokNotifikacie(String nazov) { this.nazov = nazov; }

    public String getNazov() { return nazov; }
}
