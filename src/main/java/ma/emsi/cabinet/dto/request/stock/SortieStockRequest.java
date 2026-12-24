package ma.emsi.cabinet.dto.request.stock;

/** Utilisation de produits au cabinet : le stock est pris dans les lots qui périment le plus tôt. */
public record SortieStockRequest(long idProduit, int quantite, String motif) {
}
