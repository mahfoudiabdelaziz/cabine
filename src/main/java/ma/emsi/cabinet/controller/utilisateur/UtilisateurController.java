package ma.emsi.cabinet.controller.utilisateur;

import java.util.List;

import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurCreateRequest;
import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurUpdateRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.UtilisateurService;

/** Contrôleur de l'écran « Utilisateurs » (ADMIN). */
public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    public List<UtilisateurDetailsDto> lister() {
        return service.lister();
    }

    public UtilisateurDetailsDto creer(String login, char[] motDePasse, String nomComplet, Role role) {
        return service.creer(new UtilisateurCreateRequest(login, new String(motDePasse), nomComplet, role));
    }

    public UtilisateurDetailsDto modifier(long id, String login, String nomComplet, Role role, boolean actif,
                                          char[] nouveauMotDePasse) {
        return service.modifier(new UtilisateurUpdateRequest(id, login, nomComplet, role, actif,
                new String(nouveauMotDePasse)));
    }

    public UtilisateurDetailsDto changerStatut(long id, boolean actif) {
        return service.changerStatut(id, actif);
    }
}
