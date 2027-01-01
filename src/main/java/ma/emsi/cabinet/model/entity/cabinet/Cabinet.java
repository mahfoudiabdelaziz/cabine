package ma.emsi.cabinet.model.entity.cabinet;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

/**
 * Le cabinet dentaire (table cabinet, une seule ligne) : identité imprimée sur les documents et horaires
 * appliqués à l'agenda.
 * @param id         null avant l'enregistrement
 * @param ice        identifiant commun de l'entreprise (15 chiffres), facultatif, imprimé sur les factures
 * @param dureeRdv   durée proposée pour un rendez-vous, en minutes
 */
public record Cabinet(Long id, String nom, String adresse, String ville, String telephone, String email, String ice,
                      LocalTime ouverture, LocalTime fermeture, Set<DayOfWeek> joursOuverts, int dureeRdv) {

    public Cabinet {
        joursOuverts = Set.copyOf(joursOuverts);
    }

    public Cabinet avecId(long nouvelId) {
        return new Cabinet(nouvelId, nom, adresse, ville, telephone, email, ice, ouverture, fermeture, joursOuverts,
                dureeRdv);
    }

    public boolean ouvertLe(DayOfWeek jour) {
        return joursOuverts.contains(jour);
    }

    /** Vrai si tout le créneau tient dans les heures d'ouverture du même jour. */
    public boolean horairesRespectes(LocalDateTime debut, LocalDateTime fin) {
        return debut.toLocalDate().equals(fin.toLocalDate())
                && !debut.toLocalTime().isBefore(ouverture)
                && !fin.toLocalTime().isAfter(fermeture);
    }
}
