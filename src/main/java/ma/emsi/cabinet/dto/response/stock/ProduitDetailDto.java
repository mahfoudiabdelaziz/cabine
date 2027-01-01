package ma.emsi.cabinet.dto.response.stock;

import java.util.List;

/** Détail d'un produit : ses lots en stock (péremption la plus proche d'abord) et ses derniers mouvements. */
public record ProduitDetailDto(ProduitStockDto produit, List<LotDto> lots, List<MouvementDto> mouvements) {

    public ProduitDetailDto {
        lots = List.copyOf(lots);
        mouvements = List.copyOf(mouvements);
    }
}
