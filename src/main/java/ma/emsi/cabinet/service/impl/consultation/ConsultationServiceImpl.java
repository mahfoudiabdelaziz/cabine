package ma.emsi.cabinet.service.impl.consultation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.mapper.consultation.ConsultationDtoMapper;
import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvInfoDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.model.entity.consultation.Intervention;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.repository.api.consultation.ActeRepo;
import ma.emsi.cabinet.repository.api.consultation.ConsultationLookupRepo;
import ma.emsi.cabinet.repository.api.consultation.ConsultationRepo;
import ma.emsi.cabinet.repository.api.consultation.InterventionRepo;
import ma.emsi.cabinet.service.api.consultation.ConsultationService;
import ma.emsi.cabinet.service.api.consultation.ConsultationValidator;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;

/**
 * Module Consultations et actes (Marouan).
 *
 * <p>Sécurité : chaque cas d'utilisation commence par {@link #exigerMedecin()} (rôle MEDECIN dans la session
 * ET compte encore actif en base). Les contrôles d'accès sont faits AVANT d'ouvrir une transaction : à
 * l'intérieur, on ne lève que des ServiceException, que JdbcTransactionManager relance telles quelles.</p>
 */
public class ConsultationServiceImpl implements ConsultationService {

    // Cycle de vie du rendez-vous partagé avec le module Rendez-vous (Souhaila)
    static final String RDV_ARRIVE = "ARRIVE";
    static final String RDV_EN_COURS = "EN_COURS";
    static final String RDV_TERMINE = "TERMINE";

    private final ConsultationRepo consultationRepo;
    private final InterventionRepo interventionRepo;
    private final ActeRepo acteRepo;
    private final ConsultationLookupRepo lookupRepo;
    private final ConsultationValidator validator;
    private final JdbcTransactionManager transactionManager;
    private final SessionService session;

    public ConsultationServiceImpl(ConsultationRepo consultationRepo, InterventionRepo interventionRepo,
                                   ActeRepo acteRepo, ConsultationLookupRepo lookupRepo,
                                   ConsultationValidator validator, JdbcTransactionManager transactionManager,
                                   SessionService session) {
        this.consultationRepo = consultationRepo;
        this.interventionRepo = interventionRepo;
        this.acteRepo = acteRepo;
        this.lookupRepo = lookupRepo;
        this.validator = validator;
        this.transactionManager = transactionManager;
        this.session = session;
    }

    // ------------------------------------------------------------ données de référence

    @Override
    public List<DossierOptionDto> listerDossiers() {
        exigerMedecin();
        return lookupRepo.findDossiers();
    }

    @Override
    public List<RdvOptionDto> listerRdvDisponibles(Long dossierId) {
        long medecinId = exigerMedecin();
        if (dossierId == null) {
            return List.of();
        }
        return lookupRepo.findRdvDisponibles(dossierId, medecinId);
    }

    // ------------------------------------------------------------ lecture

    @Override
    public List<ConsultationSummaryDto> historique(Long dossierId) {
        exigerMedecin();                                  // secret médical : réservé au médecin
        if (dossierId == null) {
            throw ChampsInvalidesException.sur("dossier", "Choisissez le dossier du patient");
        }
        Map<Long, String> noms = lookupRepo.nomsMedecins();
        return consultationRepo.findByDossierId(dossierId).stream()
                .map(c -> {
                    c.setInterventions(interventionRepo.findByConsultationId(c.getId()));
                    return ConsultationDtoMapper.toSummary(c, noms.getOrDefault(c.getMedecinId(), "?"));
                })
                .toList();
    }

    @Override
    public ConsultationDetailsDto consulter(Long consultationId) {
        exigerMedecin();
        return details(charger(consultationId));
    }

    // ------------------------------------------------------------ création

    @Override
    public ConsultationDetailsDto creer(ConsultationCreateRequest request) {
        long medecinId = exigerMedecin();
        Map<String, String> erreurs = validator.validerCreation(request);
        if (!erreurs.isEmpty()) {
            throw new ChampsInvalidesException(erreurs);
        }
        if (!lookupRepo.dossierExists(request.dossierId())) {
            throw ChampsInvalidesException.sur("dossier", "Dossier patient introuvable");
        }

        // On prépare toutes les interventions AVANT d'écrire : si une seule est invalide, rien n'est enregistré
        Map<String, String> erreursLignes = new LinkedHashMap<>();
        List<Intervention> lignes = new ArrayList<>();
        for (int i = 0; i < request.interventions().size(); i++) {
            try {
                lignes.add(preparer(request.interventions().get(i)));
            } catch (ChampsInvalidesException e) {
                int numero = i + 1;
                e.getErreurs().forEach((champ, msg) -> erreursLignes.put("ligne" + numero + "." + champ,
                        "Ligne " + numero + " : " + msg));
            }
        }
        if (!erreursLignes.isEmpty()) {
            throw new ChampsInvalidesException(erreursLignes);
        }

        // Transaction : RDV verrouillé + consultation + interventions + RDV EN_COURS, tout ou rien
        Long id = transactionManager.execute(() -> {
            if (request.rdvId() != null) {
                verifierEtDemarrerRdv(request.rdvId(), request.dossierId(), medecinId);
            }
            Consultation c = new Consultation();
            c.setDossierId(request.dossierId());
            c.setMedecinId(medecinId);
            c.setRdvId(request.rdvId());
            c.setDateConsultation(request.dateConsultation());
            c.setObservation(nettoyer(request.observation()));
            c.setStatut(StatutConsultation.BROUILLON);
            try {
                consultationRepo.save(c);
            } catch (DuplicateEntryException e) {        // deux postes ont lié le même RDV au même instant
                throw ChampsInvalidesException.sur("rdv", e.getMessage());
            }
            for (Intervention ligne : lignes) {
                ligne.setConsultationId(c.getId());
                interventionRepo.save(ligne);
            }
            return c.getId();
        });
        return details(charger(id));
    }

    /**
     * Cycle de vie partagé avec le module Rendez-vous :
     * patient ARRIVE -> consultation créée -> RDV EN_COURS -> consultation clôturée -> RDV TERMINE.
     */
    private void verifierEtDemarrerRdv(Long rdvId, Long dossierId, long medecinId) {
        RdvInfoDto rdv = lookupRepo.findRdvPourMiseAJour(rdvId);
        if (rdv == null) {
            throw ChampsInvalidesException.sur("rdv", "Rendez-vous introuvable");
        }
        if (!dossierId.equals(rdv.dossierId())) {
            throw ChampsInvalidesException.sur("rdv", "Ce rendez-vous appartient à un autre patient");
        }
        if (rdv.medecinId() == null || rdv.medecinId() != medecinId) {
            throw ChampsInvalidesException.sur("rdv", "Ce rendez-vous est prévu avec un autre médecin");
        }
        if (consultationRepo.existsByRdvId(rdvId)) {
            throw ChampsInvalidesException.sur("rdv", "Une consultation existe déjà pour ce rendez-vous");
        }
        if (RDV_EN_COURS.equals(rdv.statut())) {
            return;                                      // déjà démarré depuis la file d'attente
        }
        if (!RDV_ARRIVE.equals(rdv.statut())) {
            throw ChampsInvalidesException.sur("rdv",
                    "Le patient doit être marqué ARRIVÉ avant la consultation (statut actuel : " + rdv.statut() + ")");
        }
        if (!lookupRepo.changerStatutRdv(rdvId, RDV_ARRIVE, RDV_EN_COURS)) {
            throw ChampsInvalidesException.sur("rdv",
                    "Vérifiez l’arrivée du jour, l’ordre de passage et vos disponibilités dans la salle d’attente.");
        }
    }

    // ------------------------------------------------------------ modification

    @Override
    public ConsultationDetailsDto modifier(ConsultationUpdateRequest request) {
        long medecinId = exigerMedecin();
        Map<String, String> erreurs = validator.validerModification(request);
        if (!erreurs.isEmpty()) {
            throw new ChampsInvalidesException(erreurs);
        }
        transactionManager.execute(() -> {
            Consultation c = chargerModifiable(request.consultationId(), medecinId);
            c.setDateConsultation(request.dateConsultation());
            c.setObservation(nettoyer(request.observation()));
            if (!consultationRepo.updateBrouillon(c)) {
                throw new ServiceException("Consultation clôturée : elle ne peut plus être modifiée");
            }
            return null;
        });
        return details(charger(request.consultationId()));
    }

    @Override
    public ConsultationDetailsDto ajouterIntervention(Long consultationId, InterventionRequest request) {
        long medecinId = exigerMedecin();
        Intervention ligne = preparer(request);
        transactionManager.execute(() -> {
            Consultation c = chargerModifiable(consultationId, medecinId);
            ligne.setConsultationId(c.getId());
            return interventionRepo.save(ligne);
        });
        return details(charger(consultationId));
    }

    @Override
    public InterventionDto verifierIntervention(InterventionRequest request) {
        exigerMedecin();
        return ConsultationDtoMapper.toDto(preparer(request));
    }

    @Override
    public ConsultationDetailsDto supprimerIntervention(Long consultationId, Long interventionId) {
        long medecinId = exigerMedecin();
        transactionManager.execute(() -> {
            Consultation c = chargerModifiable(consultationId, medecinId);
            Intervention ligne = interventionId == null ? null : interventionRepo.findById(interventionId);
            if (ligne == null || !ligne.getConsultationId().equals(c.getId())) {
                throw new ServiceException("Cette intervention n'appartient pas à la consultation");
            }
            return interventionRepo.deleteById(interventionId);
        });
        return details(charger(consultationId));
    }

    // ------------------------------------------------------------ clôture

    @Override
    public ConsultationDetailsDto cloturer(Long consultationId) {
        long medecinId = exigerMedecin();
        transactionManager.execute(() -> {
            valider(chargerModifiable(consultationId, medecinId));
            return null;
        });
        return details(charger(consultationId));
    }

    @Override
    public ConsultationDetailsDto modifierEtCloturer(ConsultationUpdateRequest request) {
        long medecinId = exigerMedecin();
        Map<String, String> erreurs = validator.validerModification(request);
        if (!erreurs.isEmpty()) {
            throw new ChampsInvalidesException(erreurs);
        }
        transactionManager.execute(() -> {
            Consultation c = chargerModifiable(request.consultationId(), medecinId);
            verifierCloturable(c);                         // avant toute écriture
            c.setDateConsultation(request.dateConsultation());
            c.setObservation(nettoyer(request.observation()));
            consultationRepo.updateBrouillon(c);
            valider(c);
            return null;
        });
        return details(charger(request.consultationId()));
    }

    private static void verifierCloturable(Consultation c) {
        if (c.getInterventions().isEmpty()) {
            throw new ServiceException("Impossible de clôturer : ajoutez au moins un acte réalisé");
        }
    }

    /** BROUILLON -> VALIDEE, puis RDV EN_COURS -> TERMINE. Appelée dans une transaction, ligne verrouillée. */
    private void valider(Consultation c) {
        verifierCloturable(c);
        if (!consultationRepo.valider(c.getId())) {
            throw new ServiceException("Cette consultation est déjà clôturée");
        }
        if (c.getRdvId() != null) {
            lookupRepo.changerStatutRdv(c.getRdvId(), RDV_EN_COURS, RDV_TERMINE);
        }
    }

    // ------------------------------------------------------------ outils internes

    /**
     * Médecin connecté (session) dont le compte est encore actif en base : un compte désactivé
     * par l'administrateur pendant la session perd l'accès tout de suite.
     * @return l'identifiant du médecin connecté
     */
    private long exigerMedecin() {
        long id = session.exigerRole(Role.MEDECIN).id();
        if (!lookupRepo.isMedecinActif(id)) {
            throw new AccessDeniedException("Votre compte médecin est désactivé : reconnectez-vous.");
        }
        return id;
    }

    /** Transforme la saisie en intervention : copie du libellé et du prix au moment de l'enregistrement. */
    private Intervention preparer(InterventionRequest request) {
        Acte acte = request == null || request.acteId() == null ? null : acteRepo.findById(request.acteId());
        Map<String, String> erreurs = validator.validerIntervention(request, acte);
        if (!erreurs.isEmpty()) {
            throw new ChampsInvalidesException(erreurs);
        }
        BigDecimal prix = request.prixUnitaire() != null ? request.prixUnitaire() : acte.getPrixBase();
        String dent = request.dent() == null || request.dent().isBlank() ? null : request.dent().trim();
        return new Intervention(null, null, acte.getId(), acte.getLibelle(), dent,
                request.quantite(), prix.setScale(2, RoundingMode.HALF_UP));
    }

    private Consultation charger(Long id) {
        Consultation c = id == null ? null : consultationRepo.findById(id);
        if (c == null) {
            throw new ServiceException("Consultation introuvable");
        }
        c.setInterventions(interventionRepo.findByConsultationId(c.getId()));
        return c;
    }

    /**
     * Consultation en BROUILLON appartenant au médecin connecté (BF-21).
     * Appelée dans une transaction : la ligne est verrouillée (FOR UPDATE), donc une clôture
     * depuis un autre poste attend la fin de cette opération.
     */
    private Consultation chargerModifiable(Long consultationId, long medecinId) {
        Consultation c = consultationId == null ? null : consultationRepo.findByIdForUpdate(consultationId);
        if (c == null) {
            throw new ServiceException("Consultation introuvable");
        }
        if (c.getMedecinId() != medecinId) {
            throw new ServiceException("Seul le médecin qui a ouvert la consultation peut la modifier");
        }
        if (!c.isModifiable()) {
            throw new ServiceException("Consultation clôturée : elle ne peut plus être modifiée");
        }
        c.setInterventions(interventionRepo.findByConsultationId(c.getId()));
        return c;
    }

    private ConsultationDetailsDto details(Consultation c) {
        return ConsultationDtoMapper.toDetails(c, lookupRepo.nomsMedecins().getOrDefault(c.getMedecinId(), "?"));
    }

    private static String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
