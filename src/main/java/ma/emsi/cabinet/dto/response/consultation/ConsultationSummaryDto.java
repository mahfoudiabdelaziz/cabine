package ma.emsi.cabinet.dto.response.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ma.emsi.cabinet.model.enums.StatutConsultation;

/** Ligne de l'historique des consultations d'un dossier. */
public record ConsultationSummaryDto(Long id, LocalDateTime dateConsultation, String medecin,
                                     StatutConsultation statut, int nombreActes, BigDecimal total) {
}
