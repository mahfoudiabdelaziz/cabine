package ma.emsi.cabinet.dto.response.cabinet;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/** Cabinet tel que l'écran l'affiche. */
public record CabinetDto(long id, String nom, String adresse, String ville, String telephone, String email, String ice,
                         LocalTime ouverture, LocalTime fermeture, Set<DayOfWeek> joursOuverts, int dureeRdv) {
}
