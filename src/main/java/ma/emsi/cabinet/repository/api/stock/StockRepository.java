package ma.emsi.cabinet.repository.api.stock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.stock.Lot;
import ma.emsi.cabinet.model.entity.stock.Mouvement;
import ma.emsi.cabinet.model.entity.stock.Produit;

/** Produits, lots et mouvements du stock (tables stock_produits, stock_lots, stock_mouvements). */
public interface StockRepository {

    List<Produit> produitsActifs();

    Optional<Produit> findProduit(long idProduit);

    /** Vrai si un autre produit (actif ou non) porte déjà ce nom, sans tenir compte des majuscules. */
    boolean nomExiste(String nom, Long saufIdProduit);

    long saveProduit(Produit produit);

    void majProduit(Produit produit);

    /** Lots dont il reste une quantité, tous produits confondus (pour calculer l'inventaire en une requête). */
    List<Lot> lotsEnStock();

    /** Lots d'un produit dont il reste une quantité : péremption la plus proche d'abord, sans date à la fin. */
    List<Lot> lots(long idProduit);

    /** Lot déjà reçu avec le même numéro et la même péremption (une nouvelle livraison s'y ajoute). */
    Optional<Lot> lotIdentique(long idProduit, String numero, LocalDate peremption);

    long saveLot(Lot lot);

    void majQuantite(long idLot, int quantite);

    long saveMouvement(Mouvement mouvement);

    /** Derniers mouvements du produit, du plus récent au plus ancien. */
    List<Mouvement> mouvements(long idProduit, int limite);
}
