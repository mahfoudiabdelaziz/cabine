package ma.emsi.cabinet.dto.request.consultation;

import java.time.LocalDateTime;

/** Modification d'une consultation encore en BROUILLON (BF-21). */
public record ConsultationUpdateRequest(Long consultationId, LocalDateTime dateConsultation, String observation) {
}
