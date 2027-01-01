package ma.emsi.cabinet.service.api.patient;

import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto;

/** Historique d'un patient réuni dans son dossier médical. */
public interface SuiviPatientService {

    /** Médecin : tout ; secrétaire : la situation financière seulement (secret médical). */
    SuiviPatientDto suivi(long idPatient);
}
