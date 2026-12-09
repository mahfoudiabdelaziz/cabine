package ma.emsi.cabinet.dto.response.patient;

import java.util.List;

/** Page de patients prête à être affichée dans une JTable. */
public record PatientPageDto(
        List<PatientSummaryDto> patients,
        int page,
        int pageSize,
        long totalElements,
        int totalPages
) { }
