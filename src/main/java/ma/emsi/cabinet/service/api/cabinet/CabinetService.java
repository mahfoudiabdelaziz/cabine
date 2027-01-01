package ma.emsi.cabinet.service.api.cabinet;

import java.time.LocalDateTime;
import java.util.Optional;

import ma.emsi.cabinet.dto.request.cabinet.CabinetRequest;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;

/** Création et configuration du cabinet dentaire (administrateur), utilisées par tous les modules. */
public interface CabinetService {

    /** Fiche du cabinet, vide tant que l'administrateur ne l'a pas créée. */
    Optional<CabinetDto> trouver();

    /** Crée le cabinet la première fois, puis met à jour sa configuration. Réservé à l'administrateur. */
    CabinetDto enregistrer(CabinetRequest requete);

    /** En-tête des documents imprimés : fiche du cabinet, sinon valeurs cabinet.* de application.properties. */
    EnteteCabinetDto entete();

    /**
     * Refuse un rendez-vous en dehors des jours et des heures d'ouverture.
     * Tant que le cabinet n'est pas créé, aucun horaire n'est imposé.
     */
    void verifierOuverture(LocalDateTime debut, LocalDateTime fin);
}
