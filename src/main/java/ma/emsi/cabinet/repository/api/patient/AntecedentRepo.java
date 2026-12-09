package ma.emsi.cabinet.repository.api.patient;

import java.util.Collection;
import java.util.List;
import ma.emsi.cabinet.model.enums.TypeAntecedent;
import ma.emsi.cabinet.model.entity.patient.Antecedent;
import ma.emsi.cabinet.repository.api.CrudRepo;

/** Accès au référentiel des antécédents et aux choix des patients. */
public interface AntecedentRepo extends CrudRepo<Antecedent, Long> {

    List<Antecedent> findActifs();

    List<Antecedent> findByType(TypeAntecedent type);

    List<Antecedent> findByPatientId(Long patientId);

    void replaceForPatient(Long patientId, Collection<Antecedent> antecedents);
}
