package ma.emsi.cabinet.service.api.patient;

import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;

/** Orchestre l'enregistrement transactionnel complet d'un patient. */
public interface PatientRegistrationService {

    PatientDetailsDto register(PatientCreateRequest request);
}
