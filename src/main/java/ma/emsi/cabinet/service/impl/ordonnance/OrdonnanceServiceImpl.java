package ma.emsi.cabinet.service.impl.ordonnance;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.ordonnance.LigneOrdonnanceRequest;
import ma.emsi.cabinet.dto.request.ordonnance.OrdonnanceCreateRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.ordonnance.ConsultationReference;
import ma.emsi.cabinet.model.entity.ordonnance.Medicament;
import ma.emsi.cabinet.model.entity.ordonnance.Ordonnance;
import ma.emsi.cabinet.model.entity.ordonnance.OrdonnanceMedicament;
import ma.emsi.cabinet.repository.api.ordonnance.ConsultationReferenceRepository;
import ma.emsi.cabinet.repository.api.ordonnance.MedicamentRepository;
import ma.emsi.cabinet.repository.api.ordonnance.OrdonnanceRepository;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.api.ordonnance.OrdonnanceService;
import ma.emsi.cabinet.util.Validation;

/**
 * Règles du module Ordonnances :
 * <ul>
 *   <li>seul un médecin y accède (secret médical) ;</li>
 *   <li>une ordonnance est rattachée à une consultation existante, du médecin connecté ;</li>
 *   <li>au moins un médicament, actif, sans doublon, avec posologie, durée (1 à 365 jours) et quantité (1 à 99) ;</li>
 *   <li>l'ordonnance et ses lignes sont enregistrées dans une seule transaction.</li>
 * </ul>
 */
public class OrdonnanceServiceImpl implements OrdonnanceService {

    static final int MAX_LIGNES = 15;
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrdonnanceRepository ordonnances;
    private final MedicamentRepository medicaments;
    private final ConsultationReferenceRepository consultations;
    private final SessionService session;
    private final TransactionManager transactions;

    public OrdonnanceServiceImpl(OrdonnanceRepository ordonnances, MedicamentRepository medicaments,
                                 ConsultationReferenceRepository consultations, SessionService session,
                                 TransactionManager transactions) {
        this.ordonnances = ordonnances;
        this.medicaments = medicaments;
        this.consultations = consultations;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public List<ConsultationOptionDto> consultationsDuMedecin() {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        return consultations.findByMedecin(medecin.id()).stream().map(OrdonnanceMapper::versDto).toList();
    }

    @Override
    public List<MedicamentDto> medicamentsDisponibles() {
        session.exigerRole(Role.MEDECIN);
        return medicaments.findActifs().stream().map(OrdonnanceMapper::versDto).toList();
    }

    @Override
    public OrdonnanceDetailsDto emettre(OrdonnanceCreateRequest r) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        if (r.idConsultation() <= 0) {
            throw new ValidationException("Choisissez la consultation à laquelle rattacher l'ordonnance.");
        }
        ConsultationReference consultation = consultations.findById(r.idConsultation())
                .orElseThrow(() -> new ValidationException("Consultation n° " + r.idConsultation()
                        + " introuvable : une ordonnance doit être rattachée à une consultation existante."));
        if (consultation.idMedecin() != medecin.id()) {
            throw new AccessDeniedException("Seul le médecin de la consultation peut émettre son ordonnance.");
        }
        String remarques = Validation.texteFacultatif(r.remarques(), "Les remarques", 500);
        List<OrdonnanceMedicament> lignes = validerLignes(r.lignes());

        return transactions.executer(() -> {
            Ordonnance ordonnance = new Ordonnance(nouveauNumero(), consultation, medecin.nomComplet(),
                    LocalDate.now(), remarques, lignes);
            ordonnances.save(ordonnance);
            return OrdonnanceMapper.versDto(ordonnance);
        });
    }

    @Override
    public List<OrdonnanceDetailsDto> ordonnancesDuMedecin() {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        return ordonnances.findByMedecin(medecin.id()).stream().map(OrdonnanceMapper::versDto).toList();
    }

    @Override
    public List<OrdonnanceDetailsDto> ordonnancesDeLaConsultation(long idConsultation) {
        session.exigerRole(Role.MEDECIN);
        return ordonnances.findByConsultation(idConsultation).stream().map(OrdonnanceMapper::versDto).toList();
    }

    @Override
    public OrdonnanceDetailsDto trouver(long idOrdonnance) {
        session.exigerRole(Role.MEDECIN);
        return ordonnances.findById(idOrdonnance).map(OrdonnanceMapper::versDto)
                .orElseThrow(() -> new ValidationException("Ordonnance introuvable."));
    }

    private List<OrdonnanceMedicament> validerLignes(List<LigneOrdonnanceRequest> saisies) {
        if (saisies == null || saisies.isEmpty()) {
            throw new ValidationException("Ajoutez au moins un médicament à l'ordonnance.");
        }
        if (saisies.size() > MAX_LIGNES) {
            throw new ValidationException("Une ordonnance contient au plus " + MAX_LIGNES + " médicaments.");
        }
        Set<Long> dejaPrescrits = new HashSet<>();
        List<OrdonnanceMedicament> lignes = new ArrayList<>();
        for (LigneOrdonnanceRequest saisie : saisies) {
            if (saisie == null) {
                throw new ValidationException("Ligne d'ordonnance vide.");
            }
            Medicament medicament = medicaments.findById(saisie.idMedicament())
                    .filter(Medicament::isActif)
                    .orElseThrow(() -> new ValidationException("Médicament introuvable ou retiré du catalogue."));
            if (!dejaPrescrits.add(medicament.getId())) {
                throw new ValidationException("Le médicament « " + medicament.getLibelle() + " » figure deux fois.");
            }
            String posologie = Validation.texteObligatoire(saisie.posologie(),
                    "La posologie de « " + medicament.getNom() + " »", 200);
            if (saisie.dureeJours() < 1 || saisie.dureeJours() > 365) {
                throw new ValidationException("La durée de « " + medicament.getNom() + " » doit être entre 1 et 365 jours.");
            }
            if (saisie.quantite() < 1 || saisie.quantite() > 99) {
                throw new ValidationException("La quantité de « " + medicament.getNom() + " » doit être entre 1 et 99.");
            }
            lignes.add(new OrdonnanceMedicament(medicament, posologie, saisie.dureeJours(), saisie.quantite()));
        }
        return lignes;
    }

    private static String nouveauNumero() {
        return "ORD-" + LocalDate.now().format(JOUR) + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}
