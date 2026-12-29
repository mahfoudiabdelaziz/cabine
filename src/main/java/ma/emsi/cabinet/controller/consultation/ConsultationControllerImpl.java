package ma.emsi.cabinet.controller.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.service.api.consultation.ActeService;
import ma.emsi.cabinet.service.api.consultation.ConsultationService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/** Contrôleur de l'écran Consultations : aucune règle métier ici, seulement la traduction écran -> services. */
public class ConsultationControllerImpl implements ConsultationController {

    private final ConsultationService consultationService;
    private final ActeService acteService;
    private final SessionService session;

    public ConsultationControllerImpl(ConsultationService consultationService, ActeService acteService,
                                      SessionService session) {
        this.consultationService = consultationService;
        this.acteService = acteService;
        this.session = session;
    }

    @Override
    public String medecinConnecte() {
        UtilisateurDetailsDto u = session.getUtilisateur();
        return u == null ? "" : u.nomComplet();
    }

    @Override
    public long idMedecinConnecte() {
        UtilisateurDetailsDto u = session.getUtilisateur();
        return u == null ? -1 : u.id();
    }

    @Override
    public List<DossierOptionDto> dossiers() {
        return consultationService.listerDossiers();
    }

    @Override
    public List<RdvOptionDto> rdvDisponibles(Long dossierId) {
        return consultationService.listerRdvDisponibles(dossierId);
    }

    @Override
    public List<ConsultationSummaryDto> historique(Long dossierId) {
        return consultationService.historique(dossierId);
    }

    @Override
    public ConsultationDetailsDto ouvrir(Long consultationId) {
        return consultationService.consulter(consultationId);
    }

    @Override
    public ConsultationDetailsDto creer(Long dossierId, Long rdvId, LocalDateTime date, String observation,
                                        List<InterventionRequest> lignes) {
        return consultationService.creer(new ConsultationCreateRequest(dossierId, rdvId, date, observation, lignes));
    }

    @Override
    public ConsultationDetailsDto modifier(Long consultationId, LocalDateTime date, String observation) {
        return consultationService.modifier(new ConsultationUpdateRequest(consultationId, date, observation));
    }

    @Override
    public ConsultationDetailsDto enregistrerEtCloturer(Long consultationId, LocalDateTime date, String observation) {
        return consultationService.modifierEtCloturer(new ConsultationUpdateRequest(consultationId, date, observation));
    }

    @Override
    public InterventionRequest ligne(Long acteId, String dent, Integer quantite, BigDecimal prix) {
        return new InterventionRequest(acteId, dent, quantite, prix);
    }

    @Override
    public InterventionDto verifierLigne(InterventionRequest ligne) {
        return consultationService.verifierIntervention(ligne);
    }

    @Override
    public ConsultationDetailsDto ajouterLigne(Long consultationId, InterventionRequest ligne) {
        return consultationService.ajouterIntervention(consultationId, ligne);
    }

    @Override
    public ConsultationDetailsDto retirerLigne(Long consultationId, Long interventionId) {
        return consultationService.supprimerIntervention(consultationId, interventionId);
    }

    @Override
    public List<ActeDto> actesActifs() {
        return acteService.listerActifs();
    }

    @Override
    public List<ActeDto> catalogue() {
        return acteService.listerTous();
    }

    @Override
    public ActeDto enregistrerActe(Long id, String libelle, String categorie, BigDecimal tarif,
                                   boolean localise, boolean actif) {
        ActeRequest r = new ActeRequest(id, libelle, categorie, tarif, localise, actif);
        return id == null ? acteService.creer(r) : acteService.modifier(r);
    }

    @Override
    public ActeDto changerActivationActe(Long id, boolean actif) {
        return acteService.changerActivation(id, actif);
    }
}
