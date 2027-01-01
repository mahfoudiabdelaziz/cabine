package ma.emsi.cabinet.dto.response.stock;

import java.util.List;

/**
 * Inventaire filtré, et compteurs d'alertes calculés sur tous les produits actifs (pas seulement les filtrés).
 */
public record InventaireDto(List<ProduitStockDto> produits, long totalProduits, long ruptures, long aCommander,
                            long peremptionsProches, long perimes) {

    public InventaireDto {
        produits = List.copyOf(produits);
    }
}
