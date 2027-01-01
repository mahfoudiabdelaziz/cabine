package ma.emsi.cabinet.controller.stock;

import java.time.LocalDate;

import ma.emsi.cabinet.dto.request.stock.EntreeStockRequest;
import ma.emsi.cabinet.dto.request.stock.FiltreStockRequest;
import ma.emsi.cabinet.dto.request.stock.ProduitRequest;
import ma.emsi.cabinet.dto.request.stock.SortieStockRequest;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.service.api.stock.StockService;

/** Contrôleur de l'écran « Stock » (Abdelaziz). */
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    public InventaireDto inventaire(String recherche, CategorieProduit categorie, boolean alertesSeulement) {
        return service.inventaire(new FiltreStockRequest(recherche, categorie, alertesSeulement));
    }

    public ProduitDetailDto detail(long idProduit) {
        return service.detail(idProduit);
    }

    public ProduitStockDto creerProduit(String nom, CategorieProduit categorie, String unite, int seuil,
                                        String fournisseur) {
        return service.creerProduit(new ProduitRequest(nom, categorie, unite, seuil, fournisseur));
    }

    public ProduitStockDto modifierProduit(long idProduit, String nom, CategorieProduit categorie, String unite,
                                           int seuil, String fournisseur) {
        return service.modifierProduit(idProduit, new ProduitRequest(nom, categorie, unite, seuil, fournisseur));
    }

    public void desactiver(long idProduit) {
        service.desactiver(idProduit);
    }

    public ProduitDetailDto entree(long idProduit, int quantite, String numeroLot, LocalDate peremption, String motif) {
        return service.entree(new EntreeStockRequest(idProduit, quantite, numeroLot, peremption, motif));
    }

    public ProduitDetailDto sortie(long idProduit, int quantite, String motif) {
        return service.sortie(new SortieStockRequest(idProduit, quantite, motif));
    }

    public ProduitDetailDto retirerPerimes(long idProduit) {
        return service.retirerPerimes(idProduit);
    }
}
