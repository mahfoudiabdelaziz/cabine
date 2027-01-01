package ma.emsi.cabinet.dto.response.patient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Ce que les autres modules savent d'un patient, affiché dans son dossier médical.
 * @param soinsVisibles faux pour la secrétaire : consultations, ordonnances et certificats sont réservés au médecin
 */
public record SuiviPatientDto(boolean soinsVisibles, List<Consultation> consultations, List<Ordonnance> ordonnances,
                              List<Certificat> certificats, List<Facture> factures) {

    public record Consultation(LocalDateTime date, String medecin, String actes, BigDecimal total, boolean cloturee) {
    }

    public record Ordonnance(LocalDate date, String numero, String medecin, String medicaments) {
    }

    public record Certificat(LocalDate date, String numero, String type, String medecin, boolean annule) {
    }

    public record Facture(LocalDate date, String numero, BigDecimal total, BigDecimal paye, String statut) {

        public BigDecimal reste() {
            return total.subtract(paye);
        }
    }

    /** Ce que le patient doit encore sur ses factures. */
    public BigDecimal resteDu() {
        return factures.stream().map(Facture::reste).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
