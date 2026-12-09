package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Paiement affiché dans la facture. */
public record PaiementDto(long id, long idFacture, LocalDate datePaiement, BigDecimal montant, String mode) {
}
