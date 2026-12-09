package ma.emsi.cabinet.service.api.patient;

import java.util.Map;
import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.request.patient.PatientUpdateRequest;

/** Valide les formulaires de création et de modification d'un patient. */
public interface PatientFormValidator {

    Map<String, String> validate(PatientCreateRequest request);

    Map<String, String> validate(PatientUpdateRequest request);
}
