package ma.emsi.cabinet.dto.response.certificat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Consultation du patient proposée dans le formulaire (lien facultatif). */
public record ConsultationOptionDto(long id, LocalDateTime date, String statut) {

    private static final DateTimeFormatter QUAND = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    @Override
    public String toString() {
        return "Consultation du " + date.format(QUAND) + ("VALIDEE".equals(statut) ? "" : "  (brouillon)");
    }
}
