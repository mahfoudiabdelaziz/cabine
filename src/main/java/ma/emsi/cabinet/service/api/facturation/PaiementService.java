package ma.emsi.cabinet.service.api.facturation;

import java.util.List;
import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;

/** Encaissements sur les factures (médecin et secrétaire). */
public interface PaiementService {

    /**
     * Enregistre un paiement (acompte ou solde) et met à jour le statut de la facture.
     * Refusé si le montant est nul, négatif ou dépasse le reste dû.
     */
    FactureDetailsDto encaisser(PaiementRequest requete);

    List<PaiementDto> paiementsDeLaFacture(long idFacture);
}
