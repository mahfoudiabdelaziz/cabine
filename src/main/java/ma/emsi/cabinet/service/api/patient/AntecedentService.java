package ma.emsi.cabinet.service.api.patient;

import java.util.List;
import ma.emsi.cabinet.model.enums.TypeAntecedent;
import ma.emsi.cabinet.model.entity.patient.Antecedent;
import ma.emsi.cabinet.dto.response.patient.AntecedentDto;

/** Cas d'utilisation du référentiel et des associations d'antécédents. */
public interface AntecedentService {

    List<AntecedentDto> findAll();
    List<AntecedentDto> findAvailable();
    List<AntecedentDto> findByType(TypeAntecedent type);
    AntecedentDto save(AntecedentDto antecedent);
    boolean update(AntecedentDto antecedent);
    boolean deleteById(Long idAntecedent);
    List<AntecedentDto> findByPatientId(Long idPatient);
    List<Antecedent> resolveActive(List<Long> antecedentIds);
    void replaceForPatient(Long idPatient, List<Antecedent> antecedents);
}
