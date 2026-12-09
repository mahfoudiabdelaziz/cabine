package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;

/** Situation financière d'un patient : ce qui lui a été facturé, ce qu'il a payé et ce qu'il doit encore. */
public record SituationFinanciereDto(long idPatient, String nomPatient, int nombreFactures, BigDecimal totalFacture,
                                     BigDecimal totalPaye, BigDecimal resteDu) {
}
