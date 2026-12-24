package ma.emsi.cabinet.model.entity.stock;

/**
 * Produit suivi en stock (table stock_produits).
 * @param id           null avant l'enregistrement
 * @param seuilAlerte  en dessous ou au niveau de ce stock utilisable, le produit est « à commander »
 */
public record Produit(Long id, String nom, CategorieProduit categorie, String unite, int seuilAlerte,
                      String fournisseur, boolean actif) {

    public Produit avecId(long nouvelId) {
        return new Produit(nouvelId, nom, categorie, unite, seuilAlerte, fournisseur, actif);
    }
}
