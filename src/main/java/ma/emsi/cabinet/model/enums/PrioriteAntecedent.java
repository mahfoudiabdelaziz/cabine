package ma.emsi.cabinet.model.enums;

/** Niveau d'attention requis avant de prescrire ou de réaliser un soin. */
public enum PrioriteAntecedent {
    CRITIQUE("Critique"),
    ELEVEE("Élevée"),
    MOYENNE("Moyenne"),
    FAIBLE("Faible");

    private final String libelle;

    PrioriteAntecedent(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les écrans. */
    public String libelle() {
        return libelle;
    }
}
