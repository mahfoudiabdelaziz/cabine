package ma.emsi.cabinet.repository.api.consultation;

import java.util.List;

import ma.emsi.cabinet.model.entity.consultation.Intervention;

public interface InterventionRepo {

    List<Intervention> findByConsultationId(Long consultationId);

    Intervention findById(Long id);

    Intervention save(Intervention intervention);

    /** Retire une ligne d'une consultation en BROUILLON (le service le vérifie avant). */
    boolean deleteById(Long id);
}
