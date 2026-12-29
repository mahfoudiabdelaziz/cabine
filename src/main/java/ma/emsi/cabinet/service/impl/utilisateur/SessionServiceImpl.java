package ma.emsi.cabinet.service.impl.utilisateur;

import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Garde en mémoire l'utilisateur connecté (DTO sans mot de passe).
 * Une seule instance existe : l'ApplicationContext l'injecte dans tous les services qui en ont besoin.
 * volatile : la valeur est lue aussi par les threads de fond (SwingWorker).
 */
public class SessionServiceImpl implements SessionService {

    private volatile UtilisateurDetailsDto courant;

    public SessionServiceImpl() {
    }

    @Override
    public void ouvrir(UtilisateurDetailsDto utilisateur) {
        this.courant = utilisateur;
    }

    @Override
    public void fermer() {
        this.courant = null;
    }

    @Override
    public UtilisateurDetailsDto getUtilisateur() {
        return courant;
    }

    @Override
    public boolean estConnecte() {
        return courant != null;
    }

    @Override
    public boolean aRole(Role... roles) {
        UtilisateurDetailsDto u = courant;
        if (u == null) {
            return false;
        }
        for (Role r : roles) {
            if (u.role() == r) {
                return true;
            }
        }
        return false;
    }

    @Override
    public UtilisateurDetailsDto exigerRole(Role... roles) {
        UtilisateurDetailsDto u = courant;
        if (u == null) {
            throw new AccessDeniedException("Session expirée : reconnectez-vous.");
        }
        if (!aRole(roles)) {
            throw new AccessDeniedException("Accès non autorisé pour le rôle " + u.role() + ".");
        }
        return u;
    }
}
