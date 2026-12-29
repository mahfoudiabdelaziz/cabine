package ma.emsi.cabinet.repository.api.ordonnance;

import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.ordonnance.Medicament;

/** Lecture du catalogue des médicaments. */
public interface MedicamentRepository {

    List<Medicament> findActifs();

    Optional<Medicament> findById(long id);
}
