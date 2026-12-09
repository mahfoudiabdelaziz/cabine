package ma.emsi.cabinet.service.api.patient;

import java.util.List;
import ma.emsi.cabinet.dto.request.patient.PatientGroupField;
import ma.emsi.cabinet.dto.request.patient.PatientSortField;
import ma.emsi.cabinet.dto.request.patient.PatientUpdateRequest;
import ma.emsi.cabinet.dto.request.patient.SortDirection;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.dto.response.patient.PatientPageDto;
import ma.emsi.cabinet.dto.response.patient.PatientSummaryDto;

/** Cas d'utilisation du module patient. */
public interface PatientService {

    List<PatientSummaryDto> findAll();

    List<PatientSummaryDto> getPatientsSortedByName();

    PatientDetailsDto findById(Long idPatient);

    PatientDetailsDto update(PatientUpdateRequest request);

    boolean deleteById(Long idPatient);

    List<PatientSummaryDto> findByNomLike(String nom);

    PatientPageDto findPage(int page, int pageSize, String recherche);

    PatientPageDto findPage(int page, int pageSize, String recherche,
                            PatientSortField sortField, SortDirection direction,
                            PatientGroupField groupField);

}
