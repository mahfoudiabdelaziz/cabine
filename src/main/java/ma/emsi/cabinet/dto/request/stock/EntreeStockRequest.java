package ma.emsi.cabinet.dto.request.stock;

import java.time.LocalDate;

/**
 * Réception d'une livraison.
 * @param numeroLot      facultatif (inscrit sur la boîte)
 * @param datePeremption obligatoire pour un médicament
 */
public record EntreeStockRequest(long idProduit, int quantite, String numeroLot, LocalDate datePeremption,
                                 String motif) {
}
