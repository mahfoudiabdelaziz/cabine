package ma.emsi.cabinet.dto.request.dentaire;

import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;

/** Constat sur une face d'une dent (saine, carie, obturation, fracture, à surveiller). */
public record EtatFaceRequest(long idPatient, int dent, Face face, EtatFace etat, String remarque) {
}
