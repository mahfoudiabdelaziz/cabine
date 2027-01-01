package ma.emsi.cabinet.view.notification;

import java.awt.Color;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.Icon;

import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.Pictos;

/** Icône, couleur et ancienneté d'une notification, communes à la cloche et aux annonces. */
final class StyleNotification {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM");

    private StyleNotification() {
    }

    static Icon icone(TypeNotification type, int taille) {
        return switch (type) {
            case PATIENT_ARRIVE -> badge(Symbol.USER_CHECK, Charte.VERT, Charte.VERT_DOUX, taille);
            case PATIENT_APPELE -> badge(Symbol.CALL, Charte.BLEU, Charte.BLEU_DOUX, taille);
            case SITUATION_FINANCIERE -> badge(Symbol.FINANCE, Charte.ORANGE, Charte.ORANGE_DOUX, taille);
            case PAIEMENT_RECU -> badge(Symbol.CASH, Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX, taille);
        };
    }

    static Color couleur(TypeNotification type) {
        return switch (type) {
            case PATIENT_ARRIVE -> Charte.VERT;
            case PATIENT_APPELE -> Charte.BLEU;
            case SITUATION_FINANCIERE -> Charte.ORANGE;
            case PAIEMENT_RECU -> Charte.PRIMAIRE;
        };
    }

    private static Icon badge(Symbol symbole, Color couleur, Color fond, int taille) {
        return Pictos.badge(Theme.symbol(symbole, taille / 2, couleur), fond, taille);
    }

    /** « à l'instant », « il y a 5 min », « aujourd'hui à 09:12 », « 31/12 à 17:40 ». */
    static String anciennete(LocalDateTime date, LocalDateTime maintenant) {
        long minutes = Duration.between(date, maintenant).toMinutes();
        if (minutes < 1) {
            return "à l'instant";
        }
        if (minutes < 60) {
            return "il y a " + minutes + " min";
        }
        LocalDate jour = date.toLocalDate();
        return (jour.equals(maintenant.toLocalDate()) ? "aujourd'hui" : JOUR.format(date)) + " à " + HEURE.format(date);
    }
}
