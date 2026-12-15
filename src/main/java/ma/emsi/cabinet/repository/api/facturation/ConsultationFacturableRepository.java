package ma.emsi.cabinet.repository.api.facturation;

import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable;

/**
 * Contrat entre la facturation et le module Consultations (Marouan). Deux implémentations, au choix dans
 * application.properties : {@code ConsultationFacturableDeDemonstration} (démonstration isolée) et
 * {@code MySqlConsultationFacturableRepository} (tables consultation et intervention, après intégration).
 */
public interface ConsultationFacturableRepository {

    Optional<ConsultationFacturable> findById(long idConsultation);

    /** Consultations clôturées (statut VALIDEE), les plus récentes d'abord. */
    List<ConsultationFacturable> findCloturees();
}
