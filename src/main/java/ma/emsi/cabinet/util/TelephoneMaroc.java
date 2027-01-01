package ma.emsi.cabinet.util;

import java.util.Optional;

/**
 * Numéros de portable marocains : 06 ou 07 suivis de 8 chiffres, écrits de plusieurs façons
 * (06 12 34 56 78, 0612345678, +212 612 345 678, 00212612345678…). Un numéro fixe (05…) ne reçoit
 * ni SMS ni WhatsApp.
 */
public final class TelephoneMaroc {

    private TelephoneMaroc() {
    }

    /** Numéro au format international « +2126XXXXXXXX », ou vide si ce n'est pas un portable marocain. */
    public static Optional<String> portable(String saisi) {
        if (saisi == null) {
            return Optional.empty();
        }
        String n = saisi.replaceAll("[\\s.\\-()/]", "");
        String national;
        if (n.startsWith("+212")) {
            national = n.substring(4);
        } else if (n.startsWith("00212")) {
            national = n.substring(5);
        } else if (n.startsWith("212") && n.length() == 12) {
            national = n.substring(3);
        } else if (n.startsWith("0") && n.length() == 10) {
            national = n.substring(1);
        } else {
            return Optional.empty();
        }
        if (national.startsWith("0")) {                 // +212 0612… : zéro national en trop
            national = national.substring(1);
        }
        boolean portable = national.matches("[67]\\d{8}");
        return portable ? Optional.of("+212" + national) : Optional.empty();
    }

    /** Numéro attendu par les liens wa.me : chiffres seulement, sans « + ». */
    public static String pourWhatsApp(String international) {
        return international.replace("+", "");
    }

    /** « 06 12 34 56 78 » à partir de « +212612345678 ». */
    public static String affichage(String international) {
        String national = "0" + international.substring(4);
        return national.replaceAll("(\\d{2})(?=\\d)", "$1 ");
    }
}
