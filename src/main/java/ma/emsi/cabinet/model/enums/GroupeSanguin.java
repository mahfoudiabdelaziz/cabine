package ma.emsi.cabinet.model.enums;

/** Groupes sanguins pouvant être renseignés dans la fiche du patient. */
public enum GroupeSanguin {
    A_POSITIF("A+"),
    A_NEGATIF("A-"),
    B_POSITIF("B+"),
    B_NEGATIF("B-"),
    AB_POSITIF("AB+"),
    AB_NEGATIF("AB-"),
    O_POSITIF("O+"),
    O_NEGATIF("O-"),
    INCONNU("Inconnu");

    private final String libelle;

    GroupeSanguin(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les écrans. */
    public String libelle() {
        return libelle;
    }
}
