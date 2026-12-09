package ma.emsi.cabinet.dto.response.consultation;

import java.math.BigDecimal;

public record InterventionDto(Long id, Long acteId, String libelleActe, String dent,
                              int quantite, BigDecimal prixUnitaire, BigDecimal sousTotal) {
}
