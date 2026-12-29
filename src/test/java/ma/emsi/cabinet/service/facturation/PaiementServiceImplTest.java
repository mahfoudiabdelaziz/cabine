package ma.emsi.cabinet.service.facturation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.facturation.FactureCreateRequest;
import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.demo.ConsultationFacturableDeDemonstration;
import ma.emsi.cabinet.service.impl.facturation.FactureServiceImpl;
import ma.emsi.cabinet.service.impl.facturation.PaiementServiceImpl;
import ma.emsi.cabinet.support.FacturationEnMemoire;
import ma.emsi.cabinet.support.Sessions;
import ma.emsi.cabinet.support.TransactionsSansBase;

/** Encaissements : acompte, solde, et refus quand le montant dépasse le reste dû. Facture de 650 DH (consultation 102). */
class PaiementServiceImplTest {

    private final FacturationEnMemoire base = new FacturationEnMemoire();
    private PaiementServiceImpl service;
    private long idFacture;

    @BeforeEach
    void preparer() {
        var session = Sessions.avec(3, Role.SECRETAIRE);
        var transactions = new TransactionsSansBase();
        idFacture = new FactureServiceImpl(base.factureRepository, base.paiementRepository,
                new ConsultationFacturableDeDemonstration(), session, transactions)
                .genererFacture(new FactureCreateRequest(102)).id();
        service = new PaiementServiceImpl(base.paiementRepository, base.factureRepository, session, transactions);
    }

    private static BigDecimal dh(String montant) {
        return new BigDecimal(montant);
    }

    @Test
    void unAcompteRendLaFacturePartiellePuisLeSoldeLaRendPayee() {
        var apresAcompte = service.encaisser(new PaiementRequest(idFacture, dh("300"), ModePaiement.ESPECES));
        assertEquals(StatutFacture.PARTIELLE.getLibelle(), apresAcompte.statut());
        assertEquals(0, dh("350").compareTo(apresAcompte.resteDu()));

        var apresSolde = service.encaisser(new PaiementRequest(idFacture, dh("350"), ModePaiement.CARTE));
        assertEquals(StatutFacture.PAYEE.getLibelle(), apresSolde.statut());
        assertEquals(0, apresSolde.resteDu().signum());
        assertEquals(2, apresSolde.paiements().size());
    }

    @Test
    void unEncaissementNePeutPasDepasserLeResteDu() {
        service.encaisser(new PaiementRequest(idFacture, dh("600"), ModePaiement.ESPECES));

        var erreur = assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("60"), ModePaiement.ESPECES)));
        assertTrue(erreur.getMessage().contains("dépasse le reste dû"), erreur.getMessage());
        assertEquals(1, base.paiements.size());
    }

    @Test
    void uneFacturePayeeNAcceptePlusDePaiement() {
        service.encaisser(new PaiementRequest(idFacture, dh("650"), ModePaiement.VIREMENT));

        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("1"), ModePaiement.ESPECES)));
    }

    @Test
    void montantEtModeSontControles() {
        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("0"), ModePaiement.ESPECES)));
        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("-20"), ModePaiement.ESPECES)));
        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("10.555"), ModePaiement.ESPECES)));
        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(idFacture, dh("10"), null)));
        assertThrows(ValidationException.class,
                () -> service.encaisser(new PaiementRequest(999, dh("10"), ModePaiement.ESPECES)));
        assertTrue(base.paiements.isEmpty());
    }
}
