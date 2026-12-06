package ma.emsi.cabinet.config.fixtures;

/** Classe concrète non déclarée : créée automatiquement, avec son Moteur injecté. */
public class Voiture {
    private final Moteur moteur;

    public Voiture(Moteur moteur) {
        this.moteur = moteur;
    }

    public Moteur moteur() {
        return moteur;
    }
}
