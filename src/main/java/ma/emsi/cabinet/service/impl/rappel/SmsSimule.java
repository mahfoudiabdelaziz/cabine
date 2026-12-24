package ma.emsi.cabinet.service.impl.rappel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

import ma.emsi.cabinet.service.api.rappel.EnvoiSms;

/**
 * Fournisseur SMS de démonstration : n'envoie rien, écrit le SMS dans la console et retourne une référence.
 * Pour de vrais SMS, écrire une autre classe qui implémente {@link EnvoiSms} et la déclarer dans
 * application.properties (component.envoiSms), sans toucher au reste du module.
 */
public class SmsSimule implements EnvoiSms {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final AtomicInteger compteur = new AtomicInteger();

    @Override
    public Resultat envoyer(String numero, String message) {
        String reference = "SIMU-" + LocalDateTime.now().format(HEURE) + "-" + compteur.incrementAndGet();
        System.out.println("[SMS simulé " + reference + "] vers " + numero + " : " + message);
        return Resultat.accepte(reference);
    }

    @Override
    public String description() {
        return "SMS simulés (démonstration : aucun SMS réel n'est envoyé)";
    }
}
