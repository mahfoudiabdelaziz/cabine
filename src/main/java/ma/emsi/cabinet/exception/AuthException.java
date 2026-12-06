package ma.emsi.cabinet.exception;

/** Échec de connexion : identifiants incorrects ou compte désactivé. */
public class AuthException extends CabinetException {

    private static final long serialVersionUID = 1L;

    public AuthException(String message) {
        super(message);
    }
}
