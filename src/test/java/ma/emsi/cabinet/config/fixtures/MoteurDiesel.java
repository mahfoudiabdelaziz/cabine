package ma.emsi.cabinet.config.fixtures;

public class MoteurDiesel implements Moteur {
    public MoteurDiesel() {
    }

    @Override
    public String type() {
        return "diesel";
    }
}
