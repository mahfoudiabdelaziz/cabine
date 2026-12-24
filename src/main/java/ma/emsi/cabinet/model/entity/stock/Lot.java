package ma.emsi.cabinet.model.entity.stock;

import java.time.LocalDate;

/**
 * Lot reçu d'un produit (table stock_lots) : le stock est tenu par lot pour suivre les péremptions.
 * @param peremption null pour un produit qui ne périme pas
 */
public record Lot(Long id, long idProduit, String numero, LocalDate peremption, int quantite, LocalDate dateEntree) {

    public boolean perime(LocalDate aujourdhui) {
        return peremption != null && peremption.isBefore(aujourdhui);
    }

    public Lot avecQuantite(int nouvelle) {
        return new Lot(id, idProduit, numero, peremption, nouvelle, dateEntree);
    }

    public Lot avecId(long nouvelId) {
        return new Lot(nouvelId, idProduit, numero, peremption, quantite, dateEntree);
    }
}
