package ma.emsi.cabinet.service.impl.patient;

import ma.emsi.cabinet.dto.mapper.patient.PatientDtoMapper;
import ma.emsi.cabinet.dto.request.patient.DossierMedicalUpdateRequest;
import ma.emsi.cabinet.dto.response.patient.DossierMedicalDto;
import ma.emsi.cabinet.model.entity.patient.DossierMedical;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.patient.DossierMedicalRepo;
import ma.emsi.cabinet.service.api.patient.DossierMedicalService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ServiceException;

public class DossierMedicalServiceImpl implements DossierMedicalService {

    private final DossierMedicalRepo dossierRepo;
    private final SessionService session;

    public DossierMedicalServiceImpl(DossierMedicalRepo dossierRepo,
            SessionService session) {
        this.dossierRepo = dossierRepo;
        this.session = session;
    }

    @Override public DossierMedicalDto findByPatientId(Long patientId) {
        autoriser();
        requireId(patientId, "L'identifiant du patient est obligatoire");
        return PatientDtoMapper.toDossier(dossierRepo.findByPatientId(patientId));
    }

    @Override public DossierMedical createInitialDossier(Patient patient, Long medecinId) {
        autoriser();
        if (patient == null || patient.getIdPatient() == null) {
            throw new ServiceException("Le patient enregistré est obligatoire");
        }
        patient.initialiserDossierMedical(medecinReference(medecinId));
        var dossier = patient.getDossierMedical();
        dossier.setPatientProprietaire(patient);
        dossier.setMedecinCreateur(medecinReference(medecinId));
        return dossierRepo.save(dossier);
    }

    @Override public boolean update(DossierMedicalUpdateRequest request) {
        autoriser();
        if (request == null || request.idDossier() == null) {
            throw new ServiceException("Le dossier médical et son identifiant sont obligatoires");
        }
        var dossier = dossierRepo.findById(request.idDossier());
        if (dossier == null) throw new ServiceException("Dossier médical introuvable");
        if (request.numeroDossier() == null || request.numeroDossier().isBlank()) {
            throw new ServiceException("Le numéro du dossier est obligatoire");
        }
        dossier.setNumeroDossier(request.numeroDossier().trim());
        dossier.setMedecinCreateur(medecinReference(request.medecinCreateurId()));
        return dossierRepo.update(dossier);
    }

    private Utilisateur medecinReference(Long id) {
        if (id == null) return null;
        requireId(id, "L'identifiant du médecin est invalide");
        var medecin = new Utilisateur();
        medecin.setId(id);
        return medecin;
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }

    /** Le module Patient est réservé au personnel du cabinet (médecin, secrétaire) : l'administrateur n'en est pas acteur. */
    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }
}
