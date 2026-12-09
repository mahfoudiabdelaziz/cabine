package ma.emsi.cabinet.exception;

/** Violation d'une contrainte UNIQUE en base (code MySQL 1062) : le service la traduit en message clair. */
public class DuplicateEntryException extends RepositoryException {

    private static final long serialVersionUID = 1L;

    public DuplicateEntryException(String message, Throwable cause) {
        super(message, cause);
    }
}
