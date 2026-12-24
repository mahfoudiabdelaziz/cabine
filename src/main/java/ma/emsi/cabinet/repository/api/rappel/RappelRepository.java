package ma.emsi.cabinet.repository.api.rappel;

import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.rappel.Rappel;

/** Historique des rappels (table rappels). On n'efface jamais une trace. */
public interface RappelRepository {

    /** Enregistre le rappel et retourne son identifiant. */
    long save(Rappel rappel);

    /** Dernier rappel envoyé ou ouvert pour ce rendez-vous (les échecs ne comptent pas). */
    Optional<Rappel> dernierReussi(long idRdv);

    List<Rappel> parRendezVous(long idRdv);
}
