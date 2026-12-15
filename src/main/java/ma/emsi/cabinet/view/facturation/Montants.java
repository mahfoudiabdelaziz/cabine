package ma.emsi.cabinet.view.facturation;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import ma.emsi.cabinet.exception.ValidationException;

/** Affichage et saisie des montants en dirhams (« 1 250,00 DH »). */
public final class Montants {

    private static final DecimalFormatSymbols SYMBOLES = DecimalFormatSymbols.getInstance(Locale.FRANCE);

    private Montants() {
    }

    public static String formater(BigDecimal montant) {
        DecimalFormat format = new DecimalFormat("#,##0.00", SYMBOLES);
        return format.format(montant == null ? BigDecimal.ZERO : montant) + " DH";
    }

    /** Accepte « 350 », « 350,50 » ou « 350.50 ». */
    public static BigDecimal lire(String texte) {
        if (texte == null || texte.isBlank()) {
            throw new ValidationException("Saisissez le montant.");
        }
        try {
            return new BigDecimal(texte.strip().replace(" ", "").replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Montant invalide : « " + texte.strip() + " ».");
        }
    }
}
