package ma.emsi.cabinet.dto.request.consultation;

import java.math.BigDecimal;

/**
 * Saisie d'une intervention (acte réalisé).
 * prixUnitaire null = tarif du catalogue ; dent null = acte global.
 */
public record InterventionRequest(Long acteId, String dent, Integer quantite, BigDecimal prixUnitaire) {
}
