package ma.emsi.cabinet.model.entity.dentaire;

/** Famille d'une dent, déduite de sa position dans l'arcade (numérotation FDI). */
public enum TypeDent {
    INCISIVE("Incisive"),
    CANINE("Canine"),
    PREMOLAIRE("Prémolaire"),
    MOLAIRE("Molaire");

    private final String libelle;

    TypeDent(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    /** Vrai pour les dents de devant : leur face « occlusale » est un bord incisif. */
    public boolean anterieure() {
        return this == INCISIVE || this == CANINE;
    }

    /** Nombre de racines dessinées en 3D : une seule sauf pour les molaires (3 en haut, 2 en bas). */
    public int racines(boolean maxillaire) {
        if (this != MOLAIRE) {
            return 1;
        }
        return maxillaire ? 3 : 2;
    }
}
