package ma.emsi.cabinet.model.entity.dentaire;

import java.time.LocalDateTime;

/**
 * État enregistré d'une dent d'un patient (table dents_patient).
 * @param nomMedecin rempli à la lecture (jointure sur utilisateur), ignoré à l'écriture
 */
public record EtatDentPatient(long idPatient, int dent, EtatDent etat, String remarque, LocalDateTime majLe,
                              long idMedecin, String nomMedecin) {
}
