package ma.emsi.cabinet.dto.request.stock;

import ma.emsi.cabinet.model.entity.stock.CategorieProduit;

/**
 * Filtre de l'inventaire.
 * @param categorie null pour toutes les catégories
 */
public record FiltreStockRequest(String recherche, CategorieProduit categorie, boolean alertesSeulement) {
}
