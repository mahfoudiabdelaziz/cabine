package ma.emsi.cabinet.service.api.utilisateur;

import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;

/** Utilisateur actuellement connecté (une seule session par application de bureau). */
public interface SessionService {

    void ouvrir(UtilisateurDetailsDto utilisateur);

    void fermer();

    /** L'utilisateur connecté, ou null. */
    UtilisateurDetailsDto getUtilisateur();

    boolean estConnecte();

    /** Vrai si l'utilisateur connecté a l'un des rôles donnés. */
    boolean aRole(Role... roles);

    /**
     * Retourne l'utilisateur connecté s'il a l'un des rôles donnés.
     * @throws ma.emsi.cabinet.exception.AccessDeniedException sinon (ou si personne n'est connecté)
     */
    UtilisateurDetailsDto exigerRole(Role... roles);
}
