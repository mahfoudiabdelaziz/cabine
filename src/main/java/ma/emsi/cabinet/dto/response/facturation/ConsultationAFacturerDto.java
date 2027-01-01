package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Consultation clôturée qui n'a pas encore de facture. */
public record ConsultationAFacturerDto(long idConsultation, String nomPatient, String nomMedecin, LocalDateTime date,
                                       BigDecimal montant) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public String toString() {
        return "N° " + idConsultation + " — " + (date == null ? "" : date.format(FORMAT)) + " — " + nomPatient
                + " — " + String.format(Locale.FRANCE, "%,.2f DH", montant);
    }
}
