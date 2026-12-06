package ma.emsi.cabinet.exception;

/** Classe mère des erreurs « métier » : leur message peut être affiché tel quel à l'utilisateur. */
public class CabinetException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CabinetException(String message) {
        super(message);
    }

    public CabinetException(String message, Throwable cause) {
        super(message, cause);
    }
}
