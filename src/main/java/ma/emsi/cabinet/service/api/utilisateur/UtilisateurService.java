package ma.emsi.cabinet.service.api.utilisateur;

import java.util.List;

import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurCreateRequest;
import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurUpdateRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;

/** Gestion des comptes utilisateurs. Toutes les opérations sont réservées au rôle ADMIN. */
public interface UtilisateurService {

    List<UtilisateurDetailsDto> lister();

    UtilisateurDetailsDto creer(UtilisateurCreateRequest requete);

    UtilisateurDetailsDto modifier(UtilisateurUpdateRequest requete);

    /** Active ou désactive un compte (pas de suppression physique). */
    UtilisateurDetailsDto changerStatut(long id, boolean actif);
}
