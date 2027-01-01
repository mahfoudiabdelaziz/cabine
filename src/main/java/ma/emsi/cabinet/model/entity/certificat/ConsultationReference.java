package ma.emsi.cabinet.model.entity.certificat;

import java.time.LocalDateTime;

/** Ce que le module Certificats lit d'une consultation (table consultation du module Consultations). */
public record ConsultationReference(long id, long idPatient, LocalDateTime date, String statut) {
}
