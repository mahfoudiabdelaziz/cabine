package ma.emsi.cabinet.service.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvInfoDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;
import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.model.entity.consultation.Intervention;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.repository.api.consultation.ActeRepo;
import ma.emsi.cabinet.repository.api.consultation.ConsultationLookupRepo;
import ma.emsi.cabinet.repository.api.consultation.ConsultationRepo;
import ma.emsi.cabinet.repository.api.consultation.InterventionRepo;

/**
 * Faux repositories en mémoire pour tester les règles du service sans MySQL.
 * Données : médecins 2 (Dr Alami) et 4 (Dr Bennani), secrétaire 3, dossiers 1 et 2 (patients 1 et 2),
 * actes 1 (global, 200 MAD) et 4 (localisé, 450 MAD), RDV 1 (dossier 1, Dr Alami, ARRIVE).
 */
final class ReposEnMemoire {

    static final long ALAMI = 2;
    static final long SECRETAIRE = 3;
    static final long BENNANI = 4;

    final Map<Long, Acte> actes = new HashMap<>();
    final Map<Long, Consultation> consultations = new HashMap<>();
    final Map<Long, Intervention> interventions = new HashMap<>();
    /** rdv id -> {dossier, médecin, statut} */
    final Map<Long, Object[]> rdvs = new HashMap<>();
    final Map<Long, Boolean> medecinsActifs = new HashMap<>(Map.of(ALAMI, true, BENNANI, true));
    private long sequence = 100;

    ReposEnMemoire() {
        actes.put(1L, new Acte(1L, "Consultation et examen", "Diagnostic", new BigDecimal("200.00"), false, true));
        actes.put(4L, new Acte(4L, "Obturation composite", "Soins", new BigDecimal("450.00"), true, true));
        actes.put(9L, new Acte(9L, "Ancien acte", "Soins", new BigDecimal("100.00"), false, false));
        rdvs.put(1L, new Object[] {1L, ALAMI, "ARRIVE"});
    }

    void ajouterRdv(long id, long dossier, long medecin, String statut) {
        rdvs.put(id, new Object[] {dossier, medecin, statut});
    }

    String statutRdv(long id) {
        return (String) rdvs.get(id)[2];
    }

    final ActeRepo acteRepo = new ActeRepo() {
        @Override public List<Acte> findAll() { return new ArrayList<>(actes.values()); }
        @Override public List<Acte> findActifs() { return actes.values().stream().filter(Acte::isActif).toList(); }
        @Override public Acte findById(Long id) { return copie(actes.get(id)); }
        @Override public boolean existsByLibelle(String libelle, Long idExclu) {
            return actes.values().stream().anyMatch(a -> a.getLibelle().equalsIgnoreCase(libelle) && !a.getId().equals(idExclu));
        }
        @Override public Acte save(Acte a) { a.setId(++sequence); actes.put(a.getId(), copie(a)); return a; }
        @Override public boolean update(Acte a) { actes.put(a.getId(), copie(a)); return true; }
    };

    final ConsultationRepo consultationRepo = new ConsultationRepo() {
        @Override public Consultation findById(Long id) { return copie(consultations.get(id)); }
        @Override public Consultation findByIdForUpdate(Long id) { return findById(id); }
        @Override public List<Consultation> findByDossierId(Long dossierId) {
            return consultations.values().stream().filter(c -> c.getDossierId().equals(dossierId))
                    .sorted(Comparator.comparing(Consultation::getDateConsultation).reversed()).map(ReposEnMemoire::copie).toList();
        }
        @Override public boolean existsByRdvId(Long rdvId) {
            return consultations.values().stream().anyMatch(c -> rdvId.equals(c.getRdvId()));
        }
        @Override public Consultation save(Consultation c) {
            if (c.getRdvId() != null && existsByRdvId(c.getRdvId())) {
                throw new DuplicateEntryException("Une consultation existe déjà pour ce rendez-vous", null);
            }
            c.setId(++sequence);
            consultations.put(c.getId(), copie(c));
            return c;
        }
        @Override public boolean updateBrouillon(Consultation c) {
            Consultation enBase = consultations.get(c.getId());
            if (enBase == null || !enBase.isModifiable()) return false;
            enBase.setDateConsultation(c.getDateConsultation());
            enBase.setObservation(c.getObservation());
            return true;
        }
        @Override public boolean valider(Long id) {
            Consultation enBase = consultations.get(id);
            if (enBase == null || !enBase.isModifiable()) return false;
            enBase.setStatut(StatutConsultation.VALIDEE);
            enBase.setDateValidation(LocalDateTime.now());
            return true;
        }
    };

    final InterventionRepo interventionRepo = new InterventionRepo() {
        @Override public List<Intervention> findByConsultationId(Long id) {
            return interventions.values().stream().filter(i -> i.getConsultationId().equals(id))
                    .sorted(Comparator.comparing(Intervention::getId)).toList();
        }
        @Override public Intervention findById(Long id) { return interventions.get(id); }
        @Override public Intervention save(Intervention i) { i.setId(++sequence); interventions.put(i.getId(), i); return i; }
        @Override public boolean deleteById(Long id) { return interventions.remove(id) != null; }
    };

    final ConsultationLookupRepo lookupRepo = new ConsultationLookupRepo() {
        @Override public List<DossierOptionDto> findDossiers() {
            return List.of(new DossierOptionDto(1L, "DM-1", "Alami Sara"), new DossierOptionDto(2L, "DM-2", "Badri Youssef"));
        }
        @Override public boolean dossierExists(Long id) { return id == 1L || id == 2L; }
        @Override public boolean isMedecinActif(Long id) { return medecinsActifs.getOrDefault(id, false); }
        @Override public Map<Long, String> nomsMedecins() { return Map.of(ALAMI, "Youssef Alami", BENNANI, "Salma Bennani"); }
        @Override public List<RdvOptionDto> findRdvDisponibles(Long dossierId, Long medecinId) {
            return rdvs.entrySet().stream()
                    .filter(e -> e.getValue()[0].equals(dossierId) && e.getValue()[1].equals(medecinId)
                            && List.of("ARRIVE", "EN_COURS").contains(e.getValue()[2])
                            && !consultationRepo.existsByRdvId(e.getKey()))
                    .map(e -> new RdvOptionDto(e.getKey(), LocalDateTime.now(), (String) e.getValue()[2])).toList();
        }
        @Override public RdvInfoDto findRdvPourMiseAJour(Long id) {
            Object[] r = rdvs.get(id);
            return r == null ? null : new RdvInfoDto(id, (Long) r[0], (Long) r[1], (String) r[2]);
        }
        @Override public boolean changerStatutRdv(Long id, String attendu, String nouveau) {
            Object[] r = rdvs.get(id);
            if (r == null || !r[2].equals(attendu)) return false;
            r[2] = nouveau;
            return true;
        }
    };

    private static Acte copie(Acte a) {
        return a == null ? null : new Acte(a.getId(), a.getLibelle(), a.getCategorie(), a.getPrixBase(), a.isLocalise(), a.isActif());
    }

    /** Copie : le service travaille sur son objet, comme avec une vraie base. */
    private static Consultation copie(Consultation c) {
        if (c == null) return null;
        Consultation k = new Consultation();
        k.setId(c.getId());
        k.setDossierId(c.getDossierId());
        k.setMedecinId(c.getMedecinId());
        k.setRdvId(c.getRdvId());
        k.setDateConsultation(c.getDateConsultation());
        k.setObservation(c.getObservation());
        k.setStatut(c.getStatut());
        k.setDateValidation(c.getDateValidation());
        return k;
    }
}
