package ma.emsi.cabinet.service.api.patient;

import ma.emsi.cabinet.model.entity.patient.DossierMedical;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.dto.request.patient.DossierMedicalUpdateRequest;
import ma.emsi.cabinet.dto.response.patient.DossierMedicalDto;

/** Cas d'utilisation du dossier médical. */
public interface DossierMedicalService {

    DossierMedicalDto findByPatientId(Long idPatient);
    DossierMedical createInitialDossier(Patient patient, Long medecinCreateurId);
    boolean update(DossierMedicalUpdateRequest request);
}
