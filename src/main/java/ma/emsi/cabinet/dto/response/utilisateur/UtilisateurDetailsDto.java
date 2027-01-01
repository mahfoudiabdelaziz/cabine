package ma.emsi.cabinet.dto.response.utilisateur;

import ma.emsi.cabinet.model.entity.utilisateur.Role;

/** Utilisateur tel qu'il est montré aux écrans : volontairement SANS le mot de passe haché. */
public record UtilisateurDetailsDto(long id, String login, String nomComplet, Role role, boolean actif) {
}
