package ma.emsi.cabinet.dto.request.stock;

import ma.emsi.cabinet.model.entity.stock.CategorieProduit;

/** Création ou modification d'un produit du stock. */
public record ProduitRequest(String nom, CategorieProduit categorie, String unite, int seuilAlerte, String fournisseur) {
}
