package ma.emsi.cabinet.service.impl.notification;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/** Une notification accompagne l'action, elle ne la bloque jamais : un échec est noté dans la console. */
final class Annonces {

    private static final Logger JOURNAL = System.getLogger(Annonces.class.getName());

    private Annonces() {
    }

    static void sansBloquer(Runnable annonce) {
        try {
            annonce.run();
        } catch (RuntimeException e) {
            JOURNAL.log(Level.WARNING, "Notification non envoyée : " + e.getMessage(), e);
        }
    }
}
