package ma.emsi.cabinet.dto.response.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Facture telle que l'écran et l'impression la montrent (montants, statut, lignes, paiements). */
public record FactureDetailsDto(long id, String numero, LocalDate dateFacture, long idConsultation, long idPatient,
                                String nomPatient, BigDecimal montantTotal, BigDecimal montantPaye,
                                BigDecimal resteDu, String statut, List<LigneFactureDto> lignes,
                                List<PaiementDto> paiements) {
}
