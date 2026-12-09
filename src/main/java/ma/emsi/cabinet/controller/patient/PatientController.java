package ma.emsi.cabinet.controller.patient;

import java.util.List;
import java.util.Map;
import ma.emsi.cabinet.dto.request.patient.*;
import ma.emsi.cabinet.dto.response.patient.*;

/**
 * Contrat des opérations exposées par un contrôleur de patients.
 *
 * <p>Adapté de DentalPro : l'écran Patients est ouvert par la fenêtre principale du projet
 * ({@code MainFrame}), donc le contrôleur n'ouvre plus de fenêtre lui-même. Il expose en plus la
 * validation des formulaires, pour que la vue n'appelle jamais un service directement.</p>
 */
public interface PatientController {

    PatientPageDto loadPage(int page, String recherche);

    PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                            SortDirection direction, PatientGroupField groupField);

    PatientDetailsDto findById(Long idPatient);

    PatientDetailsDto save(PatientCreateRequest request);

    PatientDetailsDto update(PatientUpdateRequest request);

    boolean delete(Long idPatient);

    List<PatientSummaryDto> findByNomLike(String nom);

    List<AntecedentDto> getAntecedentsDisponibles();

    List<AntecedentDto> getAllAntecedents();

    AntecedentDto saveAntecedent(AntecedentDto antecedent);

    boolean updateAntecedent(AntecedentDto antecedent);

    boolean deleteAntecedent(Long idAntecedent);

    DossierMedicalDto getDossierMedical(Long idPatient);

    boolean updateDossierMedical(DossierMedicalUpdateRequest request);

    /** Erreurs de saisie par champ (vide si le formulaire de création est valide). */
    Map<String, String> validerCreation(PatientCreateRequest request);

    /** Erreurs de saisie par champ (vide si le formulaire de modification est valide). */
    Map<String, String> validerModification(PatientUpdateRequest request);
}
