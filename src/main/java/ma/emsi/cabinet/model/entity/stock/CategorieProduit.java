package ma.emsi.cabinet.model.entity.stock;

/** Famille d'un produit du stock. La date de péremption est obligatoire pour les médicaments. */
public enum CategorieProduit {
    MEDICAMENT("Médicament", true),
    CONSOMMABLE("Consommable", false),
    HYGIENE("Hygiène et stérilisation", false),
    MATERIEL("Petit matériel", false);

    private final String libelle;
    private final boolean peremptionObligatoire;

    CategorieProduit(String libelle, boolean peremptionObligatoire) {
        this.libelle = libelle;
        this.peremptionObligatoire = peremptionObligatoire;
    }

    public String libelle() {
        return libelle;
    }

    public boolean peremptionObligatoire() {
        return peremptionObligatoire;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
