package ma.emsi.cabinet.controller.patient;

import java.util.List;
import java.util.Map;
import ma.emsi.cabinet.dto.request.patient.DossierMedicalUpdateRequest;
import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.request.patient.PatientUpdateRequest;
import ma.emsi.cabinet.dto.response.patient.*;
import ma.emsi.cabinet.service.api.patient.AntecedentService;
import ma.emsi.cabinet.service.api.patient.DossierMedicalService;
import ma.emsi.cabinet.service.api.patient.PatientFormValidator;
import ma.emsi.cabinet.service.api.patient.PatientRegistrationService;
import ma.emsi.cabinet.service.api.patient.PatientService;

public class PatientControllerImpl implements PatientController {

    private final PatientService service;
    private final PatientRegistrationService registrationService;
    private final AntecedentService antecedentService;
    private final DossierMedicalService dossierMedicalService;
    private final PatientFormValidator formValidator;

    public PatientControllerImpl(PatientService service,
                                 PatientRegistrationService registrationService,
                                 AntecedentService antecedentService,
                                 DossierMedicalService dossierMedicalService,
                                 PatientFormValidator formValidator) {
        this.service = service;
        this.registrationService = registrationService;
        this.antecedentService = antecedentService;
        this.dossierMedicalService = dossierMedicalService;
        this.formValidator = formValidator;
    }



    @Override
    public PatientPageDto loadPage(int page, String recherche) {
        return service.findPage(page, 10, recherche);
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche,
                                   ma.emsi.cabinet.dto.request.patient.PatientSortField sortField,
                                   ma.emsi.cabinet.dto.request.patient.SortDirection direction,
                                   ma.emsi.cabinet.dto.request.patient.PatientGroupField groupField) {
        return service.findPage(page, 10, recherche, sortField, direction, groupField);
    }

    @Override
    public PatientDetailsDto findById(Long idPatient) {
        return service.findById(idPatient);
    }

    @Override
    public PatientDetailsDto save(PatientCreateRequest request) {
        return registrationService.register(request);
    }

    @Override
    public PatientDetailsDto update(PatientUpdateRequest request) {
        return service.update(request);
    }

    @Override
    public boolean delete(Long idPatient) {
        return service.deleteById(idPatient);
    }

    @Override
    public List<PatientSummaryDto> findByNomLike(String nom) {
        return service.findByNomLike(nom);
    }

    @Override
    public List<AntecedentDto> getAntecedentsDisponibles() {
        return antecedentService.findAvailable();
    }

    @Override public List<AntecedentDto> getAllAntecedents() {
        return antecedentService.findAll();
    }

    @Override public AntecedentDto saveAntecedent(AntecedentDto antecedent) {
        return antecedentService.save(antecedent);
    }

    @Override public boolean updateAntecedent(AntecedentDto antecedent) {
        return antecedentService.update(antecedent);
    }

    @Override public boolean deleteAntecedent(Long idAntecedent) {
        return antecedentService.deleteById(idAntecedent);
    }

    @Override
    public DossierMedicalDto getDossierMedical(Long idPatient) {
        return dossierMedicalService.findByPatientId(idPatient);
    }

    @Override public boolean updateDossierMedical(DossierMedicalUpdateRequest request) {
        return dossierMedicalService.update(request);
    }

    @Override public Map<String, String> validerCreation(PatientCreateRequest request) {
        return formValidator.validate(request);
    }

    @Override public Map<String, String> validerModification(PatientUpdateRequest request) {
        return formValidator.validate(request);
    }
}
