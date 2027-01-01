package ma.emsi.cabinet.dto.response.certificat;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Patient proposé dans la liste de choix du formulaire. */
public record PatientOptionDto(long id, String nomComplet, String cin, LocalDate dateNaissance) {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(nomComplet);
        if (cin != null && !cin.isBlank()) {
            sb.append("  ·  ").append(cin);
        }
        if (dateNaissance != null) {
            sb.append("  ·  né(e) le ").append(dateNaissance.format(DATE));
        }
        return sb.toString();
    }
}
