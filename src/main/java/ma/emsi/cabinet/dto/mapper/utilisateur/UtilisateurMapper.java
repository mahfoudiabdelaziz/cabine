package ma.emsi.cabinet.dto.mapper.utilisateur;

import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;

/** Conversion entité -> DTO du module utilisateurs. Le mot de passe haché n'est jamais recopié dans le DTO. */
public final class UtilisateurMapper {

    private UtilisateurMapper() {
    }

    public static UtilisateurDetailsDto versDto(Utilisateur u) {
        return new UtilisateurDetailsDto(u.getId(), u.getLogin(), u.getNomComplet(), u.getRole(), u.isActif());
    }
}
