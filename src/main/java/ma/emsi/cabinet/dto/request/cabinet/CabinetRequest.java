package ma.emsi.cabinet.dto.request.cabinet;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/** Fiche du cabinet saisie par l'administrateur (création ou modification). */
public record CabinetRequest(String nom, String adresse, String ville, String telephone, String email, String ice,
                             LocalTime ouverture, LocalTime fermeture, Set<DayOfWeek> joursOuverts, int dureeRdv) {
}
