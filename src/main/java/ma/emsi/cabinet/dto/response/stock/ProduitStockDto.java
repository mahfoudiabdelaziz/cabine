package ma.emsi.cabinet.dto.response.stock;

import java.time.LocalDate;

import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.model.entity.stock.EtatStock;

/**
 * Produit avec son stock calculé à partir des lots.
 * @param stockUtilisable    quantité des lots non périmés
 * @param stockPerime        quantité des lots périmés, encore à retirer
 * @param prochainePeremption date du lot non périmé qui périme le plus tôt, null si aucune
 */
public record ProduitStockDto(long id, String nom, CategorieProduit categorie, String unite, int seuilAlerte,
                              String fournisseur, int stockUtilisable, int stockPerime, LocalDate prochainePeremption,
                              EtatStock etat) {
}
