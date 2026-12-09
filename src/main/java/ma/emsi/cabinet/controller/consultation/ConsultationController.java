package ma.emsi.cabinet.controller.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;

/**
 * Opérations de l'écran « Consultations ». La vue n'appelle que ce contrôleur, jamais un service ;
 * le contrôleur construit les requêtes (DTO) et délègue aux services.
 */
public interface ConsultationController {

    /** Nom du médecin connecté, affiché en haut de l'écran. */
    String medecinConnecte();

    /** Identifiant du médecin connecté : l'écran passe en lecture seule sur la consultation d'un confrère. */
    long idMedecinConnecte();

    List<DossierOptionDto> dossiers();

    List<RdvOptionDto> rdvDisponibles(Long dossierId);

    List<ConsultationSummaryDto> historique(Long dossierId);

    ConsultationDetailsDto ouvrir(Long consultationId);

    ConsultationDetailsDto creer(Long dossierId, Long rdvId, LocalDateTime date, String observation,
                                 List<InterventionRequest> lignes);

    ConsultationDetailsDto modifier(Long consultationId, LocalDateTime date, String observation);

    /** Enregistre la date et l'observation puis clôture, en une seule transaction (service). */
    ConsultationDetailsDto enregistrerEtCloturer(Long consultationId, LocalDateTime date, String observation);

    InterventionRequest ligne(Long acteId, String dent, Integer quantite, BigDecimal prix);

    InterventionDto verifierLigne(InterventionRequest ligne);

    ConsultationDetailsDto ajouterLigne(Long consultationId, InterventionRequest ligne);

    ConsultationDetailsDto retirerLigne(Long consultationId, Long interventionId);

    // ---- catalogue des actes

    List<ActeDto> actesActifs();

    List<ActeDto> catalogue();

    ActeDto enregistrerActe(Long id, String libelle, String categorie, BigDecimal tarif, boolean localise, boolean actif);

    ActeDto changerActivationActe(Long id, boolean actif);
}
