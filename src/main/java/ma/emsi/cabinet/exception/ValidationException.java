package ma.emsi.cabinet.exception;

/** Donnée saisie invalide (champ vide, format, longueur...). */
public class ValidationException extends CabinetException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
