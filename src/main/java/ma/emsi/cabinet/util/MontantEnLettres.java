package ma.emsi.cabinet.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Montant en toutes lettres, comme sur les factures marocaines :
 * 1 250,50 devient « mille deux cent cinquante dirhams et cinquante centimes ».
 */
public final class MontantEnLettres {

    private static final String[] UNITES = {"zéro", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit",
            "neuf", "dix", "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix-sept", "dix-huit", "dix-neuf"};
    private static final String[] DIZAINES = {"", "", "vingt", "trente", "quarante", "cinquante", "soixante"};

    private MontantEnLettres() {
    }

    public static String dirhams(BigDecimal montant) {
        BigDecimal m = montant.setScale(2, RoundingMode.HALF_UP);
        if (m.signum() < 0 || m.compareTo(new BigDecimal("999999999.99")) > 0) {
            throw new IllegalArgumentException("Montant hors limites : " + montant);
        }
        long entiers = m.longValue();
        int centimes = m.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        String texte = nombre(entiers) + (entiers > 0 && entiers % 1_000_000 == 0 ? " de" : "")
                + (entiers > 1 ? " dirhams" : " dirham");
        return centimes == 0 ? texte
                : texte + " et " + nombre(centimes) + (centimes > 1 ? " centimes" : " centime");
    }

    static String nombre(long n) {
        if (n < 20) {
            return UNITES[(int) n];
        }
        if (n < 100) {
            return dizaines((int) n);
        }
        if (n < 1000) {
            long centaines = n / 100;
            long reste = n % 100;
            String cent = centaines == 1 ? "cent" : UNITES[(int) centaines] + (reste == 0 ? " cents" : " cent");
            return reste == 0 ? cent : cent + " " + nombre(reste);
        }
        if (n < 1_000_000) {
            long milliers = n / 1000;
            long reste = n % 1000;
            // « cents » et « quatre-vingts » perdent leur s devant mille
            String mille = milliers == 1 ? "mille" : nombre(milliers).replaceAll("(cent|vingt)s$", "$1") + " mille";
            return reste == 0 ? mille : mille + " " + nombre(reste);
        }
        long millions = n / 1_000_000;
        long reste = n % 1_000_000;
        String million = nombre(millions) + (millions > 1 ? " millions" : " million");
        return reste == 0 ? million : million + " " + nombre(reste);
    }

    private static String dizaines(int n) {
        int dizaine = n / 10;
        int unite = n % 10;
        if (dizaine == 7 || dizaine == 9) {                       // soixante-dix, quatre-vingt-dix
            String base = dizaine == 7 ? "soixante" : "quatre-vingt";
            return base + (n == 71 ? " et " : "-") + UNITES[10 + unite];
        }
        if (dizaine == 8) {
            return unite == 0 ? "quatre-vingts" : "quatre-vingt-" + UNITES[unite];
        }
        if (unite == 0) {
            return DIZAINES[dizaine];
        }
        return DIZAINES[dizaine] + (unite == 1 ? " et un" : "-" + UNITES[unite]);
    }
}
