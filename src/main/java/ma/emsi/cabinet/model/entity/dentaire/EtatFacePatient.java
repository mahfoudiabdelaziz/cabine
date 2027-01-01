package ma.emsi.cabinet.model.entity.dentaire;

import java.time.LocalDateTime;

/**
 * Constat enregistré sur une face d'une dent d'un patient (table faces_dent).
 * @param nomMedecin rempli à la lecture (jointure sur utilisateur), ignoré à l'écriture
 */
public record EtatFacePatient(long idPatient, int dent, Face face, EtatFace etat, String remarque,
                              LocalDateTime constateLe, long idMedecin, String nomMedecin) {
}
