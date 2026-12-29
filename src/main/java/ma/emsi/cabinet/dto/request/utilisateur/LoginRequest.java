package ma.emsi.cabinet.dto.request.utilisateur;

/** Données saisies dans l'écran de connexion. */
public record LoginRequest(String login, String motDePasse) {

    /** Le mot de passe n'apparaît jamais dans toString(). */
    @Override
    public String toString() {
        return "LoginRequest{login='" + login + "'}";
    }
}
