package ma.emsi.cabinet.model.entity.stock;

/** Entrée (livraison), sortie (utilisation au cabinet) ou retrait d'un lot périmé. */
public enum TypeMouvement {
    ENTREE("Entrée"),
    SORTIE("Sortie"),
    PERIME("Retrait périmé");

    private final String libelle;

    TypeMouvement(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
