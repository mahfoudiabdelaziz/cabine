package ma.emsi.cabinet.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Données saisies pour enregistrer une dépense du cabinet (module d'Aya). */
public record ChargeCreateRequest(String titre, String description, BigDecimal montant, LocalDate date) {
}
