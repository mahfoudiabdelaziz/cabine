package ma.emsi.cabinet.dto.response.dentaire;

import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;

/**
 * Face d'une dent telle qu'affichée.
 * @param libelle nom adapté à la dent (« Palatine », « Bord incisif »…)
 * @param constateLe null si la face n'a jamais été notée (saine par défaut)
 */
public record FaceDto(Face face, String code, String libelle, EtatFace etat, String remarque,
                      LocalDateTime constateLe, String medecin) {
}
