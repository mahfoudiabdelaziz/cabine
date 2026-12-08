package ma.emsi.cabinet.service.shared.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs de saisie PAR CHAMP (clé = nom du champ, valeur = message) :
 * l'écran entoure chaque champ en erreur et affiche son message.
 * (Différente de exception.ValidationException du socle, qui porte un seul message.)
 */
public class ChampsInvalidesException extends ServiceException {

    private static final long serialVersionUID = 1L;

    private final Map<String, String> erreurs;

    public ChampsInvalidesException(Map<String, String> erreurs) {
        super(String.join(" ; ", erreurs.values()));
        this.erreurs = Collections.unmodifiableMap(new LinkedHashMap<>(erreurs));
    }

    public static ChampsInvalidesException sur(String champ, String message) {
        return new ChampsInvalidesException(Map.of(champ, message));
    }

    public Map<String, String> getErreurs() {
        return erreurs;
    }
}
