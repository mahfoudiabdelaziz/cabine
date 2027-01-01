package ma.emsi.cabinet.model.entity.stock;

/** Alerte d'un produit, de la plus urgente à la plus calme. */
public enum EtatStock {
    RUPTURE("Rupture"),
    PERIME("Lot périmé à retirer"),
    A_COMMANDER("À commander"),
    PEREMPTION_PROCHE("Péremption proche"),
    OK("En stock");

    private final String libelle;

    EtatStock(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    public boolean alerte() {
        return this != OK;
    }
}
