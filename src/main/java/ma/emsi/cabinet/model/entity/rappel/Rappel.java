package ma.emsi.cabinet.model.entity.rappel;

import java.time.LocalDateTime;

/**
 * Trace d'un rappel (table rappels) : à qui, par quel canal, quel message, avec quel résultat.
 * @param id             null avant l'enregistrement
 * @param telephone      numéro au format international (+2126…)
 * @param nomUtilisateur rempli à la lecture (jointure sur utilisateur)
 */
public record Rappel(Long id, long idRdv, Canal canal, String telephone, String message, StatutRappel statut,
                     LocalDateTime envoyeLe, long idUtilisateur, String nomUtilisateur, String detail) {

    public Rappel avecId(long nouvelId) {
        return new Rappel(nouvelId, idRdv, canal, telephone, message, statut, envoyeLe, idUtilisateur, nomUtilisateur,
                detail);
    }
}
