package ma.emsi.cabinet.config.fixtures;

public class MoteurElectrique implements Moteur {
    public MoteurElectrique() {
    }

    @Override
    public String type() {
        return "electrique";
    }
}
