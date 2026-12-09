package ma.emsi.cabinet.service.api.consultation;

import java.util.Map;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.model.entity.consultation.Acte;

/**
 * Validation des saisies du module. Chaque méthode retourne les erreurs par champ
 * (clé = nom du champ, valeur = message). Map vide = saisie valide.
 */
public interface ConsultationValidator {

    Map<String, String> validerCreation(ConsultationCreateRequest request);

    Map<String, String> validerModification(ConsultationUpdateRequest request);

    Map<String, String> validerIntervention(InterventionRequest request, Acte acte);

    Map<String, String> validerActe(ActeRequest request);

    /** Notation FDI : dents permanentes 11-18, 21-28, 31-38, 41-48 ; dents de lait 51-55 ... 81-85. */
    boolean isDentValide(String dent);
}
