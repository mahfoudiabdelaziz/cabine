package ma.emsi.cabinet.controller.utilisateur;

import ma.emsi.cabinet.dto.request.utilisateur.LoginRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.service.api.utilisateur.AuthService;

/**
 * Contrôleur de connexion : transforme la saisie de l'écran en DTO et appelle le service.
 * Créé par l'ApplicationContext, qui lui injecte AuthService.
 */
public class LoginController {

    private final AuthService authService;

    public LoginController(AuthService authService) {
        this.authService = authService;
    }

    public UtilisateurDetailsDto connecter(String login, char[] motDePasse) {
        return authService.connecter(new LoginRequest(login, new String(motDePasse)));
    }

    public void deconnecter() {
        authService.deconnecter();
    }

    public UtilisateurDetailsDto utilisateurConnecte() {
        return authService.utilisateurConnecte();
    }
}
