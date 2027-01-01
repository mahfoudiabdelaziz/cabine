package ma.emsi.cabinet.repository.api.patient;

import java.util.List;

import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto;

/** Lecture seule : historique d'un patient dans les autres modules, le plus récent d'abord. */
public interface SuiviPatientRepository {

    List<SuiviPatientDto.Consultation> consultations(long idPatient);

    List<SuiviPatientDto.Ordonnance> ordonnances(long idPatient);

    List<SuiviPatientDto.Certificat> certificats(long idPatient);

    List<SuiviPatientDto.Facture> factures(long idPatient);
}
