package ma.emsi.cabinet.service.api.facturation;

import java.util.List;
import ma.emsi.cabinet.dto.request.facturation.FactureCreateRequest;
import ma.emsi.cabinet.dto.response.facturation.ConsultationAFacturerDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto;

/** Cas d'utilisation des factures (médecin et secrétaire). */
public interface FactureService {

    /** Consultations clôturées qui n'ont pas encore de facture. */
    List<ConsultationAFacturerDto> consultationsAFacturer();

    /**
     * Génère la facture d'une consultation : refusée si la consultation est absente, pas encore clôturée,
     * déjà facturée ou sans acte facturable.
     */
    FactureDetailsDto genererFacture(FactureCreateRequest requete);

    /** Toutes les factures, les plus récentes d'abord. */
    List<FactureDetailsDto> lister();

    /** Une facture avec ses lignes et ses paiements. */
    FactureDetailsDto trouver(long idFacture);

    /** Supprime une facture qui n'a encore reçu aucun paiement. */
    void supprimer(long idFacture);

    /**
     * Situation financière de chaque patient : consultations clôturées à facturer, total facturé, payé, reste dû.
     * Elle change dès que le médecin clôture une consultation, sans attendre la facture.
     */
    List<SituationFinanciereDto> situationsFinancieres();
}
