package ma.emsi.cabinet.model.entity.utilisateur;

/** Rôles de l'application (mêmes valeurs que l'ENUM de la colonne utilisateur.role). */
public enum Role {
    ADMIN("Administrateur"),
    MEDECIN("Médecin"),
    SECRETAIRE("Secrétaire");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    /** Nom affiché dans les écrans. */
    public String libelle() {
        return libelle;
    }
}
