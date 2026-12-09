package ma.emsi.cabinet.util;

import java.math.BigDecimal;
import java.time.LocalDate;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.exception.ValidationException;

/** Petites vérifications réutilisées par les services. Chaque méthode lève ValidationException avec un message clair. */
public final class Validation {

    private Validation() {
    }

    /** Texte obligatoire, nettoyé des espaces, de longueur maximale donnée. */
    public static String texteObligatoire(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            throw new ValidationException(champ + " est obligatoire.");
        }
        String nettoye = valeur.strip();
        if (nettoye.length() > longueurMax) {
            throw new ValidationException(champ + " : " + longueurMax + " caractères maximum.");
        }
        return nettoye;
    }

    /** Texte facultatif : null si vide, sinon nettoyé et limité en longueur. */
    public static String texteFacultatif(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        String nettoye = valeur.strip();
        if (nettoye.length() > longueurMax) {
            throw new ValidationException(champ + " : " + longueurMax + " caractères maximum.");
        }
        return nettoye;
    }

    /** Login : 3 à 50 caractères, lettres, chiffres, point, tiret ou souligné. */
    public static String login(String valeur) {
        String login = texteObligatoire(valeur, "Le login", 50);
        if (!login.matches("[A-Za-z0-9._-]{3,50}")) {
            throw new ValidationException("Le login doit contenir 3 à 50 caractères (lettres, chiffres, . _ -).");
        }
        return login;
    }

    /** Mot de passe : 8 à 72 caractères, au moins une lettre et un chiffre (72 = limite de BCrypt). */
    public static void motDePasse(String valeur) {
        if (valeur == null || valeur.length() < 8 || valeur.length() > 72
                || !valeur.matches(".*[A-Za-z].*") || !valeur.matches(".*[0-9].*")) {
            throw new ValidationException("Le mot de passe doit contenir 8 à 72 caractères, dont au moins une lettre et un chiffre.");
        }
    }

    /** Montant strictement positif, 2 décimales au plus, compatible avec DECIMAL(12,2). */
    public static BigDecimal montant(BigDecimal valeur) {
        if (valeur == null || valeur.signum() <= 0 || valeur.compareTo(new BigDecimal("9999999999.99")) > 0
                || valeur.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Le montant doit être positif, avec deux décimales au maximum.");
        }
        return valeur.setScale(2);
    }

    public static LocalDate dateObligatoire(LocalDate valeur) {
        if (valeur == null) {
            throw new ValidationException("La date est obligatoire.");
        }
        return valeur;
    }

    public static PeriodeRequest periode(PeriodeRequest p) {
        if (p == null || p.debut() == null || p.fin() == null) {
            throw new ValidationException("Choisissez une date de début et une date de fin.");
        }
        if (p.fin().isBefore(p.debut())) {
            throw new ValidationException("La date de fin doit être après la date de début.");
        }
        return p;
    }
}
