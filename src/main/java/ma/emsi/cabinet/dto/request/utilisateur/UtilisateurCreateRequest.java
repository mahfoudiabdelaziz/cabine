package ma.emsi.cabinet.dto.request.utilisateur;

import ma.emsi.cabinet.model.entity.utilisateur.Role;

/** Données saisies pour créer un utilisateur (mot de passe en clair, haché par le service). */
public record UtilisateurCreateRequest(String login, String motDePasse, String nomComplet, Role role) {

    @Override
    public String toString() {
        return "UtilisateurCreateRequest{login='" + login + "', nomComplet='" + nomComplet + "', role=" + role + "}";
    }
}
