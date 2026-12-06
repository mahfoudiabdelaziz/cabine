package ma.emsi.cabinet.exception;

/** Erreur technique d'accès à la base (SQL, base arrêtée...). Enveloppe la SQLException d'origine. */
public class RepositoryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
