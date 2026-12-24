package ma.emsi.cabinet.service.api.stock;

import ma.emsi.cabinet.dto.request.stock.EntreeStockRequest;
import ma.emsi.cabinet.dto.request.stock.FiltreStockRequest;
import ma.emsi.cabinet.dto.request.stock.ProduitRequest;
import ma.emsi.cabinet.dto.request.stock.SortieStockRequest;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;

/** Stock des médicaments et produits du cabinet (Abdelaziz). Médecin et secrétaire. */
public interface StockService {

    /** Produits actifs avec leur stock et leur alerte, et les compteurs d'alertes. */
    InventaireDto inventaire(FiltreStockRequest filtre);

    ProduitDetailDto detail(long idProduit);

    ProduitStockDto creerProduit(ProduitRequest requete);

    ProduitStockDto modifierProduit(long idProduit, ProduitRequest requete);

    /** Retire un produit de la liste ; seulement quand il n'en reste plus en stock. */
    void desactiver(long idProduit);

    /** Réception d'une livraison : crée un lot ou complète le lot identique. */
    ProduitDetailDto entree(EntreeStockRequest requete);

    /** Utilisation au cabinet : prend d'abord dans les lots qui périment le plus tôt (jamais dans un lot périmé). */
    ProduitDetailDto sortie(SortieStockRequest requete);

    /** Retire du stock tous les lots périmés du produit, avec une trace pour chacun. */
    ProduitDetailDto retirerPerimes(long idProduit);
}
