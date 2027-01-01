package ma.emsi.cabinet.dto.request.dentaire;

import ma.emsi.cabinet.model.entity.dentaire.EtatDent;

/** Changement de l'état global d'une dent (présente, absente, implant, couronne, à extraire). */
public record EtatDentRequest(long idPatient, int dent, EtatDent etat, String remarque) {
}
