package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;

/**
 * Situation financière d'un patient.
 * @param aFacturer  actes des consultations clôturées qui n'ont pas encore de facture
 * @param resteDu    ce qui n'est pas encore payé sur les factures émises
 */
public record SituationFinanciereDto(long idPatient, String nomPatient, int nombreFactures, BigDecimal aFacturer,
                                     BigDecimal totalFacture, BigDecimal totalPaye, BigDecimal resteDu) {

    /** Tout ce que le patient doit encore : consultations à facturer et factures non soldées. */
    public BigDecimal resteAPayer() {
        return aFacturer.add(resteDu);
    }
}
