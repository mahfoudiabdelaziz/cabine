package ma.emsi.cabinet.repository.api.consultation;

import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.response.consultation.DossierOptionDto;
import ma.emsi.cabinet.dto.response.consultation.RdvInfoDto;
import ma.emsi.cabinet.dto.response.consultation.RdvOptionDto;

/**
 * Lecture des données des AUTRES modules : dossiers (Patients), médecins (socle), rendez-vous (Rendez-vous).
 * Le module Consultations les consomme sans dupliquer leur persistance. Si un module change ses tables,
 * seule l'implémentation de cette interface est à adapter.
 */
public interface ConsultationLookupRepo {

    List<DossierOptionDto> findDossiers();

    boolean dossierExists(Long dossierId);

    /** Vrai si l'utilisateur existe, a le rôle MEDECIN et son compte est actif. */
    boolean isMedecinActif(Long utilisateurId);

    /** Nom complet de chaque médecin, actif ou non (un médecin désactivé garde son nom dans l'historique). */
    Map<Long, String> nomsMedecins();

    /** RDV du dossier prévus avec ce médecin, patient arrivé (ARRIVE / EN_COURS), sans consultation. */
    List<RdvOptionDto> findRdvDisponibles(Long dossierId, Long medecinId);

    /** Dossier, médecin et statut du RDV (ligne verrouillée : FOR UPDATE), ou null s'il n'existe pas. */
    RdvInfoDto findRdvPourMiseAJour(Long rdvId);

    /** Fait avancer le cycle de vie du RDV ; false s'il n'était pas dans le statut attendu. */
    boolean changerStatutRdv(Long rdvId, String statutAttendu, String nouveauStatut);
}
