package ma.emsi.cabinet.service.impl.patient;

import java.util.List;

import ma.emsi.cabinet.dto.response.patient.SuiviPatientDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.patient.SuiviPatientRepository;
import ma.emsi.cabinet.service.api.patient.SuiviPatientService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/** Droits du dossier médical : la secrétaire ne lit ni les soins, ni les ordonnances, ni les certificats. */
public class SuiviPatientServiceImpl implements SuiviPatientService {

    private final SuiviPatientRepository suivi;
    private final SessionService session;

    public SuiviPatientServiceImpl(SuiviPatientRepository suivi, SessionService session) {
        this.suivi = suivi;
        this.session = session;
    }

    @Override
    public SuiviPatientDto suivi(long idPatient) {
        boolean medecin = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE).role() == Role.MEDECIN;
        if (idPatient <= 0) {
            throw new ValidationException("Patient invalide.");
        }
        return new SuiviPatientDto(medecin,
                medecin ? suivi.consultations(idPatient) : List.of(),
                medecin ? suivi.ordonnances(idPatient) : List.of(),
                medecin ? suivi.certificats(idPatient) : List.of(),
                suivi.factures(idPatient));
    }
}
