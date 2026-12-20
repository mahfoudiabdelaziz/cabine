package ma.emsi.cabinet.repository.api.certificat;

import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.certificat.ConsultationReference;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;

/**
 * Lecture seule des patients et des consultations dont le module Certificats a besoin.
 * Le module ne modifie jamais ces tables : elles appartiennent aux modules Patient et Consultations.
 */
public interface CertificatReferenceRepository {

    Optional<PatientReference> findPatient(long idPatient);

    /** Patients dont le nom, le prénom, le CIN ou le téléphone contient le texte (tous si vide), triés par nom. */
    List<PatientReference> rechercherPatients(String texte, int limite);

    Optional<ConsultationReference> findConsultation(long idConsultation);

    /** Consultations du patient, les plus récentes d'abord. */
    List<ConsultationReference> consultationsDuPatient(long idPatient);
}
