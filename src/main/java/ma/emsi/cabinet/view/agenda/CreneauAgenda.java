package ma.emsi.cabinet.view.agenda;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Set;

/** Dates du formulaire uniquement. La disponibilité est contrôlée à l'enregistrement. */
record CreneauAgenda(LocalDateTime debut, LocalDateTime fin) {
    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final int PAS = 15;

    CreneauAgenda {
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La fin doit être après le début.");
        }
    }

    /** Réglages de l'administrateur (écran Cabinet) : horaires, jours ouverts et durée d'un rendez-vous. */
    record Reglages(LocalTime ouverture, LocalTime fermeture, Set<DayOfWeek> jours, Duration duree) {
        static final Reglages PAR_DEFAUT = new Reglages(LocalTime.of(9, 0), LocalTime.MAX,
                EnumSet.allOf(DayOfWeek.class), Duration.ofMinutes(30));

        private boolean ouvert(LocalDateTime debut) {
            LocalDateTime fin = debut.plus(duree);
            return jours.contains(debut.getDayOfWeek()) && !debut.toLocalTime().isBefore(ouverture)
                    && fin.toLocalDate().equals(debut.toLocalDate()) && !fin.toLocalTime().isAfter(fermeture);
        }
    }

    // Premier créneau d'un nouveau rendez-vous : l'heure suivante, ou le jour affiché s'il est à venir.
    // Cabinet fermé à ce moment : on passe à la prochaine ouverture.
    static CreneauAgenda proposer(LocalDate jourAffiche, LocalDateTime maintenant, Reglages reglages) {
        LocalDateTime debut = jourAffiche != null && jourAffiche.isAfter(maintenant.toLocalDate())
                ? jourAffiche.atTime(reglages.ouverture())
                : maintenant.plusHours(1).truncatedTo(ChronoUnit.HOURS);
        for (int essais = 0; essais < 15 && !reglages.ouvert(debut); essais++) {
            LocalDate jour = debut.toLocalDate();
            debut = (debut.toLocalTime().isBefore(reglages.ouverture()) ? jour : jour.plusDays(1))
                    .atTime(reglages.ouverture());
        }
        return nouveau(debut, reglages);
    }

    static CreneauAgenda nouveau(LocalDateTime debut) {
        return nouveau(debut, Reglages.PAR_DEFAUT);
    }

    static CreneauAgenda nouveau(LocalDateTime debut, Reglages reglages) {
        return new CreneauAgenda(debut, debut.plus(reglages.duree()));
    }

    static CreneauAgenda lire(String debut, String fin) {
        try {
            return new CreneauAgenda(LocalDateTime.parse(debut.trim(), FORMAT),
                    LocalDateTime.parse(fin.trim(), FORMAT));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Format attendu : JJ/MM/AAAA HH:mm.", ex);
        }
    }

    // Sans heure (vue Mois ou changement de jour), garder l'heure saisie.
    // Sans formulaire, proposer l'heure d'ouverture ou le prochain quart d'heure pour aujourd'hui.
    static CreneauAgenda choisir(LocalDate jour, LocalTime heure, CreneauAgenda saisie,
                                 LocalDateTime maintenant) {
        return choisir(jour, heure, saisie, maintenant, Reglages.PAR_DEFAUT);
    }

    static CreneauAgenda choisir(LocalDate jour, LocalTime heure, CreneauAgenda saisie,
                                 LocalDateTime maintenant, Reglages reglages) {
        LocalDateTime cible;
        if (heure != null) {
            cible = quartHeure(jour.atTime(heure));
        } else if (saisie != null) {
            cible = jour.atTime(saisie.debut.toLocalTime());
        } else {
            cible = jour.atTime(reglages.ouverture());
            if (jour.equals(maintenant.toLocalDate()) && !cible.isAfter(maintenant)) {
                cible = quartHeure(maintenant).plusMinutes(PAS);
            }
        }
        if (!cible.toLocalDate().equals(jour) || !cible.isAfter(maintenant)) {
            throw new IllegalArgumentException("Choisissez un créneau futur dans le calendrier.");
        }
        if (saisie == null) return nouveau(cible, reglages);
        Duration duree = Duration.between(saisie.debut, saisie.fin);
        return new CreneauAgenda(cible, cible.plus(duree));
    }

    private static LocalDateTime quartHeure(LocalDateTime date) {
        return date.withMinute(date.getMinute() / PAS * PAS).withSecond(0).withNano(0);
    }
}
