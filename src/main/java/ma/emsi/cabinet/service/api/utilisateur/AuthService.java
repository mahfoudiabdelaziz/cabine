package ma.emsi.cabinet.service.api.utilisateur;

import ma.emsi.cabinet.dto.request.utilisateur.LoginRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;

public interface AuthService {

    /**
     * Vérifie le login et le mot de passe puis ouvre la session.
     * @throws ma.emsi.cabinet.exception.ValidationException champs vides
     * @throws ma.emsi.cabinet.exception.AuthException identifiants incorrects ou compte désactivé
     */
    UtilisateurDetailsDto connecter(LoginRequest requete);

    void deconnecter();

    /** L'utilisateur connecté, ou null. */
    UtilisateurDetailsDto utilisateurConnecte();
}
