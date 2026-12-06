package ma.emsi.cabinet.config.fixtures;

import java.util.Properties;

/** Reçoit une classe concrète ET les propriétés de configuration. */
public class GarageImpl implements Garage {
    private final Voiture voiture;
    private final String nom;

    public GarageImpl(Voiture voiture, Properties config) {
        this.voiture = voiture;
        this.nom = config.getProperty("garage.nom");
    }

    @Override
    public Voiture voiture() {
        return voiture;
    }

    @Override
    public String nom() {
        return nom;
    }
}
