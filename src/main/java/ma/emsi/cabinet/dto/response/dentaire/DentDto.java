package ma.emsi.cabinet.dto.response.dentaire;

import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.TypeDent;

/**
 * Une dent du schéma : état global, ses cinq faces et le nombre d'actes déjà réalisés dessus.
 * @param majLe null si l'état n'a jamais été modifié (dent présente par défaut)
 */
public record DentDto(int numero, String nom, TypeDent type, boolean maxillaire, EtatDent etat, String remarque,
                      LocalDateTime majLe, String medecin, List<FaceDto> faces, int nombreActes) {

    public DentDto {
        faces = List.copyOf(faces);
    }

    public FaceDto face(Face f) {
        return faces.stream().filter(x -> x.face() == f).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Face absente : " + f));
    }

    /** Vrai si au moins une face n'est pas saine. */
    public boolean aDesLesions() {
        return faces.stream().anyMatch(f -> f.etat() != EtatFace.SAINE);
    }
}
