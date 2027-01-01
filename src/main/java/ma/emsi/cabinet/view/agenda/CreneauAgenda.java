package ma.emsi.cabinet.view.agenda;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Dates du formulaire uniquement. La disponibilité est contrôlée à l'enregistrement. */
record CreneauAgenda(LocalDateTime debut, LocalDateTime fin) {
    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final int PAS = 15;
    private static final Duration DUREE_PAR_DEFAUT = Duration.ofMinutes(30);

    CreneauAgenda {
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La fin doit être après le début.");
        }
    }

    static CreneauAgenda nouveau(LocalDateTime debut) {
        return new CreneauAgenda(debut, debut.plus(DUREE_PAR_DEFAUT));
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
    // Sans formulaire, proposer 9 h ou le prochain quart d'heure pour aujourd'hui.
    static CreneauAgenda choisir(LocalDate jour, LocalTime heure, CreneauAgenda saisie,
                                 LocalDateTime maintenant) {
        LocalDateTime cible;
        if (heure != null) {
            cible = quartHeure(jour.atTime(heure));
        } else if (saisie != null) {
            cible = jour.atTime(saisie.debut.toLocalTime());
        } else {
            cible = jour.atTime(9, 0);
            if (jour.equals(maintenant.toLocalDate()) && !cible.isAfter(maintenant)) {
                cible = quartHeure(maintenant).plusMinutes(PAS);
            }
        }
        if (!cible.toLocalDate().equals(jour) || !cible.isAfter(maintenant)) {
            throw new IllegalArgumentException("Choisissez un créneau futur dans le calendrier.");
        }
        if (saisie == null) return nouveau(cible);
        Duration duree = Duration.between(saisie.debut, saisie.fin);
        return new CreneauAgenda(cible, cible.plus(duree));
    }

    private static LocalDateTime quartHeure(LocalDateTime date) {
        return date.withMinute(date.getMinute() / PAS * PAS).withSecond(0).withNano(0);
    }
}
