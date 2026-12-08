package ma.emsi.cabinet.service.api.consultation;

import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;

/**
 * Cas d'utilisation du module Consultations (secret médical : réservé au rôle MEDECIN).
 * Le médecin est toujours l'utilisateur connecté, lu dans la SessionService : il n'est jamais
 * passé en paramètre, donc l'écran ne peut pas agir au nom d'un autre médecin.
 */
public interface ConsultationService {

    /** Dossiers patients (module Patients). */
    List<DossierOptionDto> listerDossiers();

    /** RDV du dossier prévus avec le médecin connecté, patient arrivé, sans consultation. */
    List<RdvOptionDto> listerRdvDisponibles(Long dossierId);

    /** Historique des consultations d'un dossier (BF-12). */
    List<ConsultationSummaryDto> historique(Long dossierId);

    ConsultationDetailsDto consulter(Long consultationId);

    /** Crée une consultation et ses interventions dans une seule transaction (BF-20, BF-23). */
    ConsultationDetailsDto creer(ConsultationCreateRequest request);

    /** Modifie la date et l'observation d'une consultation en cours (BF-21). */
    ConsultationDetailsDto modifier(ConsultationUpdateRequest request);

    /** Ajoute une intervention à une consultation en cours (BF-23, BF-24). */
    ConsultationDetailsDto ajouterIntervention(Long consultationId, InterventionRequest request);

    /** Vérifie une ligne saisie avant le premier enregistrement (mêmes règles, rien n'est écrit). */
    InterventionDto verifierIntervention(InterventionRequest request);

    ConsultationDetailsDto supprimerIntervention(Long consultationId, Long interventionId);

    /** Clôture : BROUILLON -> VALIDEE, la consultation devient non modifiable (BF-21). */
    ConsultationDetailsDto cloturer(Long consultationId);

    /**
     * Enregistre la date et l'observation saisies PUIS clôture, dans UNE seule transaction :
     * si la clôture est refusée (aucun acte...), la modification n'est pas enregistrée non plus.
     */
    ConsultationDetailsDto modifierEtCloturer(ConsultationUpdateRequest request);
}
