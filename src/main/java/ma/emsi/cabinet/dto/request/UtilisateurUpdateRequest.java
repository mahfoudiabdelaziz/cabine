package ma.emsi.cabinet.dto.request;

import ma.emsi.cabinet.model.entity.Role;

/**
 * Données saisies pour modifier un utilisateur.
 * nouveauMotDePasse vide ou null = le mot de passe actuel est conservé.
 */
public record UtilisateurUpdateRequest(long id, String login, String nomComplet, Role role, boolean actif,
                                       String nouveauMotDePasse) {

    @Override
    public String toString() {
        return "UtilisateurUpdateRequest{id=" + id + ", login='" + login + "', role=" + role + ", actif=" + actif + "}";
    }
}
