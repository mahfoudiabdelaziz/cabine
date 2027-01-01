package ma.emsi.cabinet.model.entity.caisse;

import java.math.BigDecimal;
import java.time.LocalTime;

import ma.emsi.cabinet.model.entity.facturation.ModePaiement;

/** Une entrée de la caisse : un paiement reçu sur une facture (table paiements). */
public record Encaissement(long idPaiement, LocalTime heure, String numeroFacture, String nomPatient,
                           ModePaiement mode, BigDecimal montant) {
}
