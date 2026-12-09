package ma.emsi.cabinet.repository.api.patient;

import ma.emsi.cabinet.model.entity.patient.DossierMedical;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.repository.api.CrudRepo;

/** Accès aux dossiers médicaux, liés en un-à-un aux patients. */
public interface DossierMedicalRepo extends CrudRepo<DossierMedical, Long> {

    DossierMedical findByPatientId(Long patientId);

    DossierMedical findByPatient(Patient patient);
}
