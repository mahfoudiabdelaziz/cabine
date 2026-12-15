package ma.emsi.cabinet.dto.request.facturation;

import java.math.BigDecimal;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;

/** Encaissement d'un montant (acompte ou solde) sur une facture. */
public record PaiementRequest(long idFacture, BigDecimal montant, ModePaiement mode) {
}
