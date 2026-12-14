package ma.emsi.cabinet.model.entity.ordonnance;

import java.time.LocalDateTime;

/**
 * Ce que le module Ordonnances a besoin de savoir d'une consultation (module Consultations de Marouan) :
 * à quel patient et à quel médecin elle appartient. Lecture seule : l'ordonnance ne duplique pas la consultation.
 */
public record ConsultationReference(long idConsultation, long idPatient, String nomPatient, long idMedecin,
                                    LocalDateTime date, String statut) {
}
