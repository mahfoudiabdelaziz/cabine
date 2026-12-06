package ma.emsi.cabinet.exception;

/** Erreur de configuration détectée au démarrage (fichier manquant, classe introuvable, dépendance absente...). */
public class ConfigurationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
