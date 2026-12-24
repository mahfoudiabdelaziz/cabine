package ma.emsi.cabinet.view.langue;

import java.util.Locale;

/** Langues de l'interface. L'arabe s'écrit de droite à gauche : l'écran est alors mis en miroir. */
public enum Langue {
    FRANCAIS("fr", "fr-FR", "Français", false),
    ANGLAIS("en", "en-GB", "English", false),
    ARABE("ar", "ar-MA", "العربية", true);          // arabe du Maroc : chiffres 0-9 et mois « دجنبر »

    private final String code;
    private final String balise;
    private final String nom;
    private final boolean droiteAGauche;

    Langue(String code, String balise, String nom, boolean droiteAGauche) {
        this.code = code;
        this.balise = balise;
        this.nom = nom;
        this.droiteAGauche = droiteAGauche;
    }

    public String code() {
        return code;
    }

    /** Nom de la langue écrit dans cette langue (affiché tel quel dans le sélecteur). */
    public String nom() {
        return nom;
    }

    public boolean droiteAGauche() {
        return droiteAGauche;
    }

    /** Langue et pays pour les dates et les nombres (l'arabe « ar » seul écrirait les chiffres ٠١٢…). */
    public Locale locale() {
        return Locale.forLanguageTag(balise);
    }

    public static Langue depuisCode(String code) {
        for (Langue l : values()) {
            if (l.code.equals(code)) {
                return l;
            }
        }
        return FRANCAIS;
    }

    @Override
    public String toString() {
        return nom;
    }
}
