package ma.emsi.cabinet.model.entity.facturation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Ce que la facturation lit d'une consultation (module Consultations de Marouan) : le patient, le médecin,
 * le statut (seule une consultation clôturée, VALIDEE, se facture) et les actes réalisés avec leur prix.
 */
public record ConsultationFacturable(long idConsultation, long idPatient, String nomPatient, String nomMedecin,
                                     LocalDateTime date, String statut, List<ActeFacturable> actes) {

    public static final String STATUT_CLOTUREE = "VALIDEE";

    /** Acte réalisé pendant la consultation (libellé, quantité, prix unitaire appliqué). */
    public record ActeFacturable(String libelle, int quantite, BigDecimal prixUnitaire) {
    }

    public boolean estCloturee() {
        return STATUT_CLOTUREE.equals(statut);
    }

    public BigDecimal montant() {
        return actes.stream()
                .map(a -> a.prixUnitaire().multiply(BigDecimal.valueOf(a.quantite())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
