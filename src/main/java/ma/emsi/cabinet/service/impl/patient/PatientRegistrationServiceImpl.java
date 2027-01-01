package ma.emsi.cabinet.service.impl.patient;

import ma.emsi.cabinet.dto.mapper.patient.PatientDtoMapper;
import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.patient.PatientRepo;
import ma.emsi.cabinet.service.api.patient.AntecedentService;
import ma.emsi.cabinet.service.api.patient.DossierMedicalService;
import ma.emsi.cabinet.service.api.patient.PatientFormValidator;
import ma.emsi.cabinet.service.api.patient.PatientRegistrationService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;

/** Crée atomiquement le patient, son dossier initial et ses antécédents. */
public class PatientRegistrationServiceImpl implements PatientRegistrationService {

    private final PatientRepo patientRepo;
    private final AntecedentService antecedentService;
    private final DossierMedicalService dossierMedicalService;
    private final PatientFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;
    private final SessionService session;

    public PatientRegistrationServiceImpl(PatientRepo patientRepo,
            AntecedentService antecedentService,
            DossierMedicalService dossierMedicalService,
            PatientFormValidator formValidator,
            JdbcTransactionManager transactionManager,
            SessionService session) {
        this.patientRepo = patientRepo;
        this.antecedentService = antecedentService;
        this.dossierMedicalService = dossierMedicalService;
        this.formValidator = formValidator;
        this.transactionManager = transactionManager;
        this.session = session;
    }

    @Override
    public PatientDetailsDto register(PatientCreateRequest request) {
        autoriser();
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            var antecedents = antecedentService.resolveActive(request.antecedentIds());
            var patient = PatientDtoMapper.toPatient(request, antecedents, null);
            patientRepo.save(patient);
            dossierMedicalService.createInitialDossier(patient, request.medecinCreateurId());
            antecedentService.replaceForPatient(patient.getIdPatient(), antecedents);
            patient.chargerAntecedents(antecedents);
            return PatientDtoMapper.toDetails(patient);
        });
    }

    private void requireValid(java.util.Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }

    /** Le module Patient est réservé au personnel du cabinet (médecin, secrétaire) : l'administrateur n'en est pas acteur. */
    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }
}
