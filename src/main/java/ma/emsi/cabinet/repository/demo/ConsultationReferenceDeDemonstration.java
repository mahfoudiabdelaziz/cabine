package ma.emsi.cabinet.repository.demo;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.ordonnance.ConsultationReference;
import ma.emsi.cabinet.repository.api.ordonnance.ConsultationReferenceRepository;

/**
 * Consultations de démonstration, utilisées tant que le module Consultations n'est pas intégré
 * (« contexte de test » demandé pour la démonstration isolée du module Ordonnances).
 *
 * <p>Elles concernent les patients de démonstration 1, 2 et 4 et les médecins dr.alami (2) et dr.bennani (4).
 * Pour passer aux vraies consultations, remplacer dans application.properties la ligne
 * {@code dao.consultationReference} par {@code MySqlConsultationReferenceRepository}.</p>
 */
public class ConsultationReferenceDeDemonstration implements ConsultationReferenceRepository {

    private static final List<ConsultationReference> CONSULTATIONS = List.of(
            new ConsultationReference(101, 1, "Sara Alami", 2, LocalDateTime.of(2026, 12, 1, 10, 0), "VALIDEE"),
            new ConsultationReference(102, 2, "Youssef Badri", 2, LocalDateTime.of(2026, 12, 3, 15, 30), "VALIDEE"),
            new ConsultationReference(103, 4, "Mehdi Kamil", 4, LocalDateTime.of(2026, 12, 4, 9, 0), "BROUILLON"));

    @Override
    public Optional<ConsultationReference> findById(long idConsultation) {
        return CONSULTATIONS.stream().filter(c -> c.idConsultation() == idConsultation).findFirst();
    }

    @Override
    public List<ConsultationReference> findByMedecin(long idMedecin) {
        return CONSULTATIONS.stream()
                .filter(c -> c.idMedecin() == idMedecin)
                .sorted(Comparator.comparing(ConsultationReference::date).reversed())
                .toList();
    }
}
