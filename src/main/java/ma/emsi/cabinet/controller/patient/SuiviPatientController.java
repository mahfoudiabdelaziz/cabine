package ma.emsi.cabinet.controller.patient;

import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto;
import ma.emsi.cabinet.service.api.patient.SuiviPatientService;

/** Reçoit la demande de l'écran « Dossier médical ». */
public class SuiviPatientController {

    private final SuiviPatientService service;

    public SuiviPatientController(SuiviPatientService service) {
        this.service = service;
    }

    public SuiviPatientDto suivi(long idPatient) {
        return service.suivi(idPatient);
    }
}
