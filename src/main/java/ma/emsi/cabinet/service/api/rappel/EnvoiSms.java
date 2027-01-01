package ma.emsi.cabinet.service.api.rappel;

/**
 * Fournisseur de SMS. L'implémentation est choisie dans application.properties (component.envoiSms) :
 * un vrai fournisseur (Twilio, Infobip…) demande un compte payant et une clé API, jamais versionnée.
 */
public interface EnvoiSms {

    /**
     * @param numero  format international (+2126…)
     * @param message texte final, variables déjà remplacées
     */
    Resultat envoyer(String numero, String message);

    /** Nom affiché à l'écran, par exemple « SMS simulés (démonstration) ». */
    String description();

    /** Réponse du fournisseur : accepté avec une référence, ou refusé avec une raison. */
    record Resultat(boolean accepte, String detail) {

        public static Resultat accepte(String reference) {
            return new Resultat(true, reference);
        }

        public static Resultat refuse(String raison) {
            return new Resultat(false, raison);
        }
    }
}
