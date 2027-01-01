package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

/**
 * Charte graphique de DentalSoft : toutes les couleurs, polices et dimensions de l'interface.
 *
 * <p>C'est l'équivalent des variables d'une feuille CSS : un écran ne code pas ses couleurs en dur,
 * il les prend ici. Changer une valeur change toute l'application.</p>
 */
public final class Charte {

    // ----- Couleurs de marque
    public static final Color PRIMAIRE = new Color(0x0F766E);
    public static final Color PRIMAIRE_SURVOL = new Color(0x115E59);
    public static final Color PRIMAIRE_DOUX = new Color(0xE6F4F2);
    public static final Color DEGRADE_DEBUT = new Color(0x0E9384);
    public static final Color DEGRADE_FIN = new Color(0x3566D6);

    // ----- Couleurs d'accent (cartes, étiquettes, graphiques)
    public static final Color BLEU = new Color(0x2F6FEB);
    public static final Color BLEU_DOUX = new Color(0xE7EFFE);
    public static final Color VERT = new Color(0x15803D);
    public static final Color VERT_DOUX = new Color(0xE3F5EA);
    public static final Color VIOLET = new Color(0x7C4DDB);
    public static final Color VIOLET_DOUX = new Color(0xEFE9FC);
    public static final Color ORANGE = new Color(0xC2620C);
    public static final Color ORANGE_DOUX = new Color(0xFDF0E1);
    public static final Color ROUGE = new Color(0xC8314F);
    public static final Color ROUGE_DOUX = new Color(0xFCE8EC);

    // ----- Fonds, surfaces et traits
    public static final Color FOND = new Color(0xF4F7FB);
    public static final Color SURFACE = new Color(0xFFFFFF);
    public static final Color SURFACE_ALTERNEE = new Color(0xF8FAFC);
    public static final Color SURVOL = new Color(0xF1F5F9);
    public static final Color BORDURE = new Color(0xE2E8F0);
    public static final Color BORDURE_CHAMP = new Color(0xCBD5E1);
    public static final Color OMBRE = new Color(15, 23, 42);

    // ----- Textes
    public static final Color TEXTE = new Color(0x0F172A);
    public static final Color TEXTE_MOYEN = new Color(0x334155);
    public static final Color TEXTE_DOUX = new Color(0x64748B);
    public static final Color TEXTE_INVERSE = new Color(0xFFFFFF);

    // ----- Dimensions
    public static final int ARRONDI_BOUTON = 10;
    public static final int ARRONDI_CHAMP = 8;
    public static final int ARRONDI_CARTE = 16;
    public static final int HAUTEUR_LIGNE_TABLEAU = 38;
    public static final int TAILLE_TEXTE = 14;

    /** Polices essayées dans l'ordre : Segoe UI sous Windows, Inter ou Helvetica ailleurs. */
    private static final List<String> POLICES = List.of("Segoe UI", "Inter", "Helvetica Neue", "Arial");
    private static String famille;

    private Charte() {
    }

    /** Polices qui contiennent les lettres arabes (Windows, puis Linux). */
    private static final List<String> POLICES_ARABE = List.of("Segoe UI", "Tahoma", "Arial", "Noto Sans Arabic",
            "DejaVu Sans");

    /** Famille de police disponible sur la machine, la première de la liste (une police arabe en arabe). */
    public static synchronized String famille() {
        if (famille == null) {
            List<String> installees = Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            boolean arabe = ma.emsi.cabinet.view.langue.Traducteur.langue().droiteAGauche();
            famille = (arabe ? POLICES_ARABE : POLICES).stream().filter(installees::contains)
                    .filter(nom -> !arabe || new Font(nom, Font.PLAIN, 14).canDisplayUpTo("مرحبا") == -1)
                    .findFirst().orElse(Font.SANS_SERIF);
        }
        return famille;
    }

    /** Oublie la police choisie : à appeler après un changement de langue. */
    public static synchronized void reinitialiser() {
        famille = null;
    }

    public static Font police(int style, float taille) {
        return new Font(famille(), style, Math.round(taille));
    }

    public static Font texte() {
        return police(Font.PLAIN, TAILLE_TEXTE);
    }

    public static Font gras(float taille) {
        return police(Font.BOLD, taille);
    }

    /** Couleur semi-transparente, pour les ombres et les survols. */
    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
