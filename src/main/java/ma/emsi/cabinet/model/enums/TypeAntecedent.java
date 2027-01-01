package ma.emsi.cabinet.model.enums;

/** Catégories d'informations médicales importantes avant un soin dentaire. */
public enum TypeAntecedent {
    CONTRE_INDICATION("Contre-indication"),
    ALLERGIE("Allergie"),
    MALADIE_CHRONIQUE("Maladie chronique"),
    MALADIE_HEREDITAIRE("Maladie héréditaire"),
    TRAITEMENT_EN_COURS("Traitement en cours"),
    CHIRURGIE_ANTERIEURE("Chirurgie antérieure"),
    HABITUDE_A_RISQUE("Habitude à risque"),
    AUTRE("Autre");

    private final String libelle;

    TypeAntecedent(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les écrans. */
    public String libelle() {
        return libelle;
    }
}
