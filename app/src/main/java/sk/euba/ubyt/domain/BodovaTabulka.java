package sk.euba.ubyt.domain;

// Bodová tabuľka schválená vedením univerzity (GS.03, S.04)
public final class BodovaTabulka {

    public static final double ZAKLAD = 100;
    public static final double ZA_STUPEN_VSP = 25;
    public static final double BONUS_SOCIALNY = 20;
    public static final double BONUS_ZDRAVOTNY = 20;
    public static final int MAX_ZA_VZDIALENOST = 100;   // 1 bod za km, 100 km a viac = 100 bodov

    private BodovaTabulka() {}

    // UC.03 A2: študent 1. ročníka bez VŠP získa 0,00 bodov za prospech
    public static double zaProspech(Double vsp) {
        return vsp == null ? 0.0 : zaokruhli(ZAKLAD - ZA_STUPEN_VSP * (vsp - 1));
    }

    public static double zaVzdialenost(int km) {
        return Math.min(Math.max(km, 0), MAX_ZA_VZDIALENOST);
    }

    public static double body(Double vsp, int vzdialenostKm, boolean bonusSocialny, boolean bonusZdravotny) {
        return zaokruhli(zaProspech(vsp)
                + zaVzdialenost(vzdialenostKm)
                + (bonusSocialny ? BONUS_SOCIALNY : 0)
                + (bonusZdravotny ? BONUS_ZDRAVOTNY : 0));
    }

    public static double body(Ziadost z) {
        return body(z.getVsp(), z.getVzdialenostKm(), z.isBonusSocialny(), z.isBonusZdravotny());
    }

    private static double zaokruhli(double x) {
        return Math.round(x * 100) / 100.0;
    }
}
