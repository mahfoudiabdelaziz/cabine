package ma.emsi.cabinet.dto.response.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.model.enums.StatutConsultation;

/** Consultation complète telle que l'écran l'affiche (total calculé par le serveur). */
public record ConsultationDetailsDto(
        Long id, Long dossierId, Long medecinId, String medecin, Long rdvId,
        LocalDateTime dateConsultation, String observation, StatutConsultation statut,
        LocalDateTime dateValidation, List<InterventionDto> interventions, BigDecimal total) {

    public boolean modifiable() {
        return statut == StatutConsultation.BROUILLON;
    }
}
