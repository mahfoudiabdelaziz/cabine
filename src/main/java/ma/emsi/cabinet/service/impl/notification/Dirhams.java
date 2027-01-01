package ma.emsi.cabinet.service.impl.notification;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Montant écrit dans une notification : « 1 250,00 DH », comme dans les écrans. */
final class Dirhams {

    private Dirhams() {
    }

    static String formater(BigDecimal montant) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.FRANCE))
                .format(montant == null ? BigDecimal.ZERO : montant) + " DH";
    }
}
