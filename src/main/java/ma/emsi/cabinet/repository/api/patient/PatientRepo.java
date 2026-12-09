package ma.emsi.cabinet.repository.api.patient;

import java.util.List;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.repository.api.CrudRepo;

public interface PatientRepo extends CrudRepo<Patient, Long>
{


    List<Patient> findByNomLike(String mc);
}
