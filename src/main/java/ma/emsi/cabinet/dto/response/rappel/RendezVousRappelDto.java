package ma.emsi.cabinet.dto.response.rappel;

import java.time.LocalDateTime;

/**
 * Ligne de l'écran des rappels.
 * @param telephone       numéro affiché tel qu'il est dans la fiche patient
 * @param portableValide  faux si le numéro n'est pas un portable marocain (rappel impossible)
 * @param dernierRappel   résumé du dernier rappel réussi, null s'il n'y en a pas
 */
public record RendezVousRappelDto(long idRdv, LocalDateTime debut, String patient, String telephone,
                                  boolean portableValide, String medecin, String motif, String statut,
                                  String dernierRappel) {

    public boolean dejaRappele() {
        return dernierRappel != null;
    }
}
