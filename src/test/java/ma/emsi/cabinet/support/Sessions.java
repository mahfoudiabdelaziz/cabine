package ma.emsi.cabinet.support;

import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;

/** Raccourcis pour ouvrir une session de test avec un rôle donné. */
public final class Sessions {

    private Sessions() {
    }

    public static SessionServiceImpl avec(long id, Role role) {
        SessionServiceImpl s = new SessionServiceImpl();
        s.ouvrir(new UtilisateurDetailsDto(id, role.name().toLowerCase(), "Test " + role, role, true));
        return s;
    }
}
