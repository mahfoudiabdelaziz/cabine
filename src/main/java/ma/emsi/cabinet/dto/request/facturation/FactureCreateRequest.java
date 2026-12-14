package ma.emsi.cabinet.dto.request.facturation;

/** Génération de la facture d'une consultation clôturée : le reste (patient, actes, montant) vient de la consultation. */
public record FactureCreateRequest(long idConsultation) {
}
