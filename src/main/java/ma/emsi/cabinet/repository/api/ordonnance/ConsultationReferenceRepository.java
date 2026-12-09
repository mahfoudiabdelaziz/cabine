package ma.emsi.cabinet.repository.api.ordonnance;

import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.ordonnance.ConsultationReference;

/**
 * Contrat entre le module Ordonnances et le module Consultations (Marouan).
 *
 * <p>Deux implémentations, choisies dans application.properties (sans recompiler) :</p>
 * <ul>
 *   <li>{@code ConsultationReferenceDeDemonstration} : consultations de test, pour démontrer le module seul ;</li>
 *   <li>{@code MySqlConsultationReferenceRepository} : la table {@code consultation}, une fois le module de
 *       Marouan intégré.</li>
 * </ul>
 */
public interface ConsultationReferenceRepository {

    Optional<ConsultationReference> findById(long idConsultation);

    /** Consultations récentes d'un médecin (les plus récentes d'abord). */
    List<ConsultationReference> findByMedecin(long idMedecin);
}
