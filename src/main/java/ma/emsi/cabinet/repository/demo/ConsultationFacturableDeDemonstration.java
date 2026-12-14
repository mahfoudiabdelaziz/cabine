package ma.emsi.cabinet.repository.demo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable.ActeFacturable;
import ma.emsi.cabinet.repository.api.facturation.ConsultationFacturableRepository;

/**
 * Consultations de démonstration pour la facturation, tant que le module Consultations n'est pas intégré.
 * 101 et 102 sont clôturées (VALIDEE) ; 103 est encore un brouillon (sa facturation doit être refusée).
 * Pour passer aux vraies consultations : remplacer la ligne {@code dao.consultationFacturable} dans
 * application.properties par {@code MySqlConsultationFacturableRepository}.
 */
public class ConsultationFacturableDeDemonstration implements ConsultationFacturableRepository {

    private static final List<ConsultationFacturable> CONSULTATIONS = List.of(
            new ConsultationFacturable(101, 1, "Sara Alami", "Dr Youssef Alami",
                    LocalDateTime.of(2026, 12, 1, 10, 0), "VALIDEE",
                    List.of(new ActeFacturable("Consultation", 1, new BigDecimal("200.00")),
                            new ActeFacturable("Détartrage", 1, new BigDecimal("300.00")),
                            new ActeFacturable("Radiographie rétro-alvéolaire", 2, new BigDecimal("80.00")))),
            new ConsultationFacturable(102, 2, "Youssef Badri", "Dr Youssef Alami",
                    LocalDateTime.of(2026, 12, 3, 15, 30), "VALIDEE",
                    List.of(new ActeFacturable("Consultation", 1, new BigDecimal("200.00")),
                            new ActeFacturable("Soin de carie (composite)", 1, new BigDecimal("450.00")))),
            new ConsultationFacturable(103, 4, "Mehdi Kamil", "Dr Salma Bennani",
                    LocalDateTime.of(2026, 12, 4, 9, 0), "BROUILLON",
                    List.of(new ActeFacturable("Extraction simple", 1, new BigDecimal("400.00")))));

    @Override
    public Optional<ConsultationFacturable> findById(long idConsultation) {
        return CONSULTATIONS.stream().filter(c -> c.idConsultation() == idConsultation).findFirst();
    }

    @Override
    public List<ConsultationFacturable> findCloturees() {
        return CONSULTATIONS.stream()
                .filter(ConsultationFacturable::estCloturee)
                .sorted(Comparator.comparing(ConsultationFacturable::date).reversed())
                .toList();
    }
}
