package ma.emsi.cabinet.exception;

/** L'utilisateur connecté n'a pas le rôle nécessaire, ou la session est fermée. */
public class AccessDeniedException extends CabinetException {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
