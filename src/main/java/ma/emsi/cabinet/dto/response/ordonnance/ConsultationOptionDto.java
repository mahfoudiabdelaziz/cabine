package ma.emsi.cabinet.dto.response.ordonnance;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Consultation proposée dans le formulaire (celles du médecin connecté). */
public record ConsultationOptionDto(long idConsultation, String nomPatient, LocalDateTime date, String statut) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public String toString() {
        return "N° " + idConsultation + " — " + (date == null ? "" : date.format(FORMAT)) + " — " + nomPatient
                + ("VALIDEE".equals(statut) ? " (clôturée)" : " (en cours)");
    }
}
