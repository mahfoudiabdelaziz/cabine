package ma.emsi.cabinet.repository.api.rappel;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.rappel.RendezVousARappeler;

/** Lecture seule de l'agenda (table rendez_vous de Souhaila) et des patients. */
public interface RendezVousRappelRepository {

    /** Rendez-vous planifiés ou confirmés du jour donné, par heure. */
    List<RendezVousARappeler> aRappeler(LocalDate jour);

    Optional<RendezVousARappeler> findById(long idRdv);
}
