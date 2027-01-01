package ma.emsi.cabinet.controller.facturation;

import java.math.BigDecimal;
import java.util.List;
import ma.emsi.cabinet.dto.request.facturation.FactureCreateRequest;
import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.facturation.ConsultationAFacturerDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.caisse.CaisseService;
import ma.emsi.cabinet.service.api.facturation.FactureService;
import ma.emsi.cabinet.service.api.facturation.PaiementService;

/** Reçoit les actions de l'écran Facturation, construit les DTO et appelle les services. */
public class FacturationController {

    private final FactureService factures;
    private final PaiementService paiements;
    private final CaisseService caisse;
    private final CabinetService cabinet;

    public FacturationController(FactureService factures, PaiementService paiements, CaisseService caisse,
                                 CabinetService cabinet) {
        this.factures = factures;
        this.paiements = paiements;
        this.caisse = caisse;
        this.cabinet = cabinet;
    }

    public List<FactureDetailsDto> factures() {
        return factures.lister();
    }

    public List<ConsultationAFacturerDto> consultationsAFacturer() {
        return factures.consultationsAFacturer();
    }

    public FactureDetailsDto generer(long idConsultation) {
        return factures.genererFacture(new FactureCreateRequest(idConsultation));
    }

    public FactureDetailsDto detail(long idFacture) {
        return factures.trouver(idFacture);
    }

    public FactureDetailsDto encaisser(long idFacture, BigDecimal montant, ModePaiement mode) {
        return paiements.encaisser(new PaiementRequest(idFacture, montant, mode));
    }

    public void supprimer(long idFacture) {
        factures.supprimer(idFacture);
    }

    public List<SituationFinanciereDto> situations() {
        return factures.situationsFinancieres();
    }

    /** Total encaissé aujourd'hui, pour confirmer la mise à jour de la caisse après un paiement. */
    public BigDecimal caisseDuJour() {
        return caisse.totalDuJour();
    }

    /** En-tête imprimé sur la facture. */
    public EnteteCabinetDto entete() {
        return cabinet.entete();
    }
}
