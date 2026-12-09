package ma.emsi.cabinet.repository.api.ordonnance;

import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.ordonnance.Ordonnance;

/** Persistance des ordonnances et de leurs lignes. Une ordonnance émise n'est ni modifiée ni supprimée. */
public interface OrdonnanceRepository {

    /** Enregistre l'ordonnance et ses lignes, puis renseigne les identifiants générés. */
    void save(Ordonnance ordonnance);

    Optional<Ordonnance> findById(long id);

    List<Ordonnance> findByMedecin(long idMedecin);

    List<Ordonnance> findByConsultation(long idConsultation);
}
