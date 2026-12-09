package ma.emsi.cabinet.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dépense telle qu'elle est affichée dans l'historique des charges. */
public record ChargeDto(long id, LocalDate date, String titre, String description, BigDecimal montant) {
}
