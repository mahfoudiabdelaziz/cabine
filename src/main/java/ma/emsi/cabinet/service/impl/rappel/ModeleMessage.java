package ma.emsi.cabinet.service.impl.rappel;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.rappel.RendezVousARappeler;

/**
 * Modèle du message de rappel : un texte avec des variables entre accolades, remplacées pour chaque patient.
 * Variables : {patient}, {date}, {heure}, {medecin}, {cabinet}.
 */
public final class ModeleMessage {

    /** Modèle court : avec des noms usuels, le message tient dans un seul SMS (160 caractères au plus). */
    public static final String PAR_DEFAUT = "Bonjour {patient}, RDV au {cabinet} le {date} à {heure} avec {medecin}. "
            + "Prévenez-nous en cas d'empêchement.";
    public static final String VARIABLES = "{patient}, {date}, {heure}, {medecin}, {cabinet}";

    private static final Pattern VARIABLE = Pattern.compile("\\{([^{}]*)}");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH'h'mm");
    private static final int SMS_SIMPLE = 160;
    private static final int SMS_SEGMENT = 153;

    private ModeleMessage() {
    }

    /** Remplace les variables ; une variable inconnue (faute de frappe) est refusée plutôt qu'envoyée telle quelle. */
    public static String rendre(String modele, RendezVousARappeler rdv, String cabinet) {
        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("patient", rdv.nomPatient());
        valeurs.put("date", rdv.debut().format(DATE));
        valeurs.put("heure", rdv.debut().format(HEURE));
        valeurs.put("medecin", rdv.nomMedecin());
        valeurs.put("cabinet", cabinet);
        Matcher m = VARIABLE.matcher(modele);
        StringBuilder sortie = new StringBuilder();
        while (m.find()) {
            String nom = m.group(1).strip().toLowerCase(Locale.ROOT);
            String valeur = valeurs.get(nom);
            if (valeur == null) {
                throw new ValidationException("Variable inconnue dans le message : {" + m.group(1)
                        + "}. Variables possibles : " + VARIABLES + ".");
            }
            m.appendReplacement(sortie, Matcher.quoteReplacement(valeur));
        }
        m.appendTail(sortie);
        return sortie.toString().replaceAll("\\s+", " ").strip();
    }

    /** Nombre de SMS : 160 caractères pour un seul, 153 par morceau au-delà (une partie sert à les recoller). */
    public static int nombreDeSms(String texte) {
        int n = texte.length();
        return n <= SMS_SIMPLE ? 1 : (n + SMS_SEGMENT - 1) / SMS_SEGMENT;
    }
}
