package ma.emsi.cabinet.dto.request.consultation;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Création d'une consultation avec ses premières interventions (une seule transaction).
 * Le médecin n'est PAS dans la requête : c'est toujours l'utilisateur connecté (session).
 */
public record ConsultationCreateRequest(
        Long dossierId,
        Long rdvId,
        LocalDateTime dateConsultation,
        String observation,
        List<InterventionRequest> interventions) {

    public ConsultationCreateRequest {
        interventions = interventions == null ? List.of() : List.copyOf(interventions);
    }
}
