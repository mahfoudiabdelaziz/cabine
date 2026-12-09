package ma.emsi.cabinet.service.impl.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.service.api.consultation.ConsultationValidator;

/** Règles de saisie du module (les mêmes limites existent en base : CHECK, NOT NULL, longueurs). */
public class ConsultationValidatorImpl implements ConsultationValidator {

    static final int OBSERVATION_MAX = 4000;
    static final int QUANTITE_MAX = 32;                    // 32 dents au maximum
    static final BigDecimal PRIX_MAX = new BigDecimal("1000000");
    /** Tolérance pour une horloge de poste légèrement en avance. */
    static final int MINUTES_TOLEREES_FUTUR = 5;

    public ConsultationValidatorImpl() {
    }

    @Override
    public Map<String, String> validerCreation(ConsultationCreateRequest r) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null) {
            erreurs.put("formulaire", "La consultation est obligatoire");
            return erreurs;
        }
        if (r.dossierId() == null) {
            erreurs.put("dossier", "Choisissez le dossier du patient");
        }
        validerDateEtObservation(r.dateConsultation(), r.observation(), erreurs);
        return erreurs;
    }

    @Override
    public Map<String, String> validerModification(ConsultationUpdateRequest r) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null || r.consultationId() == null) {
            erreurs.put("formulaire", "La consultation à modifier est obligatoire");
            return erreurs;
        }
        validerDateEtObservation(r.dateConsultation(), r.observation(), erreurs);
        return erreurs;
    }

    private static void validerDateEtObservation(LocalDateTime date, String observation, Map<String, String> erreurs) {
        if (date == null) {
            erreurs.put("date", "La date de consultation est obligatoire");
        } else if (date.isAfter(LocalDateTime.now().plusMinutes(MINUTES_TOLEREES_FUTUR))) {
            erreurs.put("date", "La date ne peut pas être dans le futur");
        } else if (date.getYear() < 2000) {
            erreurs.put("date", "Date de consultation invalide");
        }
        if (observation != null && observation.length() > OBSERVATION_MAX) {
            erreurs.put("observation", "L'observation dépasse " + OBSERVATION_MAX + " caractères");
        }
    }

    @Override
    public Map<String, String> validerIntervention(InterventionRequest r, Acte acte) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null) {
            erreurs.put("acte", "L'intervention est obligatoire");
            return erreurs;
        }
        if (r.acteId() == null) {
            erreurs.put("acte", "Choisissez un acte");
        } else if (acte == null) {
            erreurs.put("acte", "Acte introuvable");
        } else if (!acte.isActif()) {
            erreurs.put("acte", "Cet acte est désactivé dans le catalogue");
        }

        // CA-23 : quantité nulle ou négative refusée
        if (r.quantite() == null || r.quantite() <= 0) {
            erreurs.put("quantite", "La quantité doit être supérieure à 0");
        } else if (r.quantite() > QUANTITE_MAX) {
            erreurs.put("quantite", "Quantité trop élevée (" + QUANTITE_MAX + " max)");
        }

        if (r.prixUnitaire() != null) {
            if (r.prixUnitaire().signum() < 0) {
                erreurs.put("prix", "Le prix ne peut pas être négatif");
            } else if (r.prixUnitaire().compareTo(PRIX_MAX) > 0) {
                erreurs.put("prix", "Prix trop élevé");
            }
        }

        // CA-24 : dent obligatoire pour un acte localisé, facultative pour un acte global
        String dent = r.dent() == null ? "" : r.dent().trim();
        if (!dent.isEmpty() && !isDentValide(dent)) {
            erreurs.put("dent", "Numéro de dent invalide (notation FDI, ex : 11, 36, 85)");
        } else if (dent.isEmpty() && acte != null && acte.isLocalise()) {
            erreurs.put("dent", "Cet acte concerne une dent : indiquez son numéro");
        }
        return erreurs;
    }

    @Override
    public boolean isDentValide(String dent) {
        if (dent == null || !dent.matches("\\d{2}")) {
            return false;
        }
        int quadrant = dent.charAt(0) - '0';
        int position = dent.charAt(1) - '0';
        if (quadrant >= 1 && quadrant <= 4) {
            return position >= 1 && position <= 8;      // dents permanentes
        }
        if (quadrant >= 5 && quadrant <= 8) {
            return position >= 1 && position <= 5;      // dents de lait
        }
        return false;
    }

    @Override
    public Map<String, String> validerActe(ActeRequest r) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (r == null) {
            erreurs.put("formulaire", "L'acte est obligatoire");
            return erreurs;
        }
        if (r.libelle() == null || r.libelle().isBlank()) {
            erreurs.put("libelle", "Le libellé est obligatoire");
        } else if (r.libelle().trim().length() > 150) {
            erreurs.put("libelle", "Libellé trop long (150 caractères max)");
        }
        if (r.categorie() != null && r.categorie().trim().length() > 60) {
            erreurs.put("categorie", "Catégorie trop longue (60 caractères max)");
        }
        if (r.prixBase() == null) {
            erreurs.put("prix", "Le tarif est obligatoire");
        } else if (r.prixBase().signum() <= 0) {
            erreurs.put("prix", "Le tarif doit être positif");
        } else if (r.prixBase().compareTo(PRIX_MAX) > 0) {
            erreurs.put("prix", "Tarif trop élevé");
        }
        return erreurs;
    }
}
