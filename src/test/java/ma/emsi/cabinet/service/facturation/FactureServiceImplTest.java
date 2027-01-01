package ma.emsi.cabinet.service.facturation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.facturation.FactureCreateRequest;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.facturation.Paiement;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.demo.ConsultationFacturableDeDemonstration;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.impl.facturation.FactureServiceImpl;
import ma.emsi.cabinet.support.FacturationEnMemoire;
import ma.emsi.cabinet.support.Sessions;
import ma.emsi.cabinet.support.TransactionsSansBase;

/**
 * Génération des factures, testée sans base : faux repositories en mémoire et consultations de démonstration
 * (101 : 200 + 300 + 2 × 80 = 660 DH, clôturée ; 102 : 650 DH, clôturée ; 103 : brouillon).
 */
class FactureServiceImplTest {

    private final FacturationEnMemoire base = new FacturationEnMemoire();

    private FactureServiceImpl service(SessionService session) {
        return new FactureServiceImpl(base.factureRepository, base.paiementRepository,
                new ConsultationFacturableDeDemonstration(), session, new TransactionsSansBase());
    }

    @Test
    void laFactureReprendLesActesDeLaConsultationCloturee() {
        var facture = service(Sessions.avec(3, Role.SECRETAIRE)).genererFacture(new FactureCreateRequest(101));

        assertTrue(facture.numero().startsWith("FAC-"), facture.numero());
        assertEquals("Sara Alami", facture.nomPatient());
        assertEquals(3, facture.lignes().size());
        assertEquals(0, new BigDecimal("660.00").compareTo(facture.montantTotal()));
        assertEquals(0, facture.resteDu().compareTo(facture.montantTotal()));
        assertEquals("Non payée", facture.statut());
    }

    @Test
    void uneSeuleFactureParConsultation() {
        var service = service(Sessions.avec(2, Role.MEDECIN));
        service.genererFacture(new FactureCreateRequest(101));

        var erreur = assertThrows(ValidationException.class, () -> service.genererFacture(new FactureCreateRequest(101)));
        assertTrue(erreur.getMessage().contains("existe déjà"), erreur.getMessage());
        assertEquals(1, base.factures.size());
    }

    @Test
    void refuseeSiLaConsultationNEstPasClotureeOuAbsente() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        var brouillon = assertThrows(ValidationException.class, () -> service.genererFacture(new FactureCreateRequest(103)));
        assertTrue(brouillon.getMessage().contains("n'est pas clôturée"), brouillon.getMessage());
        assertThrows(ValidationException.class, () -> service.genererFacture(new FactureCreateRequest(999)));
        assertTrue(base.factures.isEmpty());
    }

    @Test
    void lesConsultationsDejaFactureesNeSontPlusProposees() {
        var service = service(Sessions.avec(3, Role.SECRETAIRE));
        assertEquals(2, service.consultationsAFacturer().size());

        service.genererFacture(new FactureCreateRequest(102));
        var restantes = service.consultationsAFacturer();
        assertEquals(1, restantes.size());
        assertEquals(101L, restantes.get(0).idConsultation());
    }

    @Test
    void uneFactureDejaRegleeEnPartieNePeutPasEtreSupprimee() {
        var service = service(Sessions.avec(3, Role.SECRETAIRE));
        var facture = service.genererFacture(new FactureCreateRequest(102));
        base.paiements.add(new Paiement(facture.id(), LocalDate.now(), new BigDecimal("100.00"), ModePaiement.ESPECES));

        assertThrows(ValidationException.class, () -> service.supprimer(facture.id()));
        assertEquals(1, base.factures.size());
    }

    @Test
    void laSituationFinanciereAdditionneFacturesEtPaiements() {
        var service = service(Sessions.avec(3, Role.SECRETAIRE));
        var facture = service.genererFacture(new FactureCreateRequest(102));
        base.paiements.add(new Paiement(facture.id(), LocalDate.now(), new BigDecimal("250.00"), ModePaiement.CARTE));

        var situations = service.situationsFinancieres();
        assertEquals(2, situations.size(), "deux patients : un sans facture, un avec une facture en cours");

        var sansFacture = situations.get(0);                         // la plus grosse somme à payer d'abord
        assertEquals(0, new BigDecimal("660.00").compareTo(sansFacture.aFacturer()), "consultation 101 clôturée");
        assertEquals(0, sansFacture.nombreFactures());
        assertEquals(0, new BigDecimal("660.00").compareTo(sansFacture.resteAPayer()));

        var avecFacture = situations.get(1);
        assertEquals(0, BigDecimal.ZERO.compareTo(avecFacture.aFacturer()));
        assertEquals(0, new BigDecimal("650.00").compareTo(avecFacture.totalFacture()));
        assertEquals(0, new BigDecimal("250.00").compareTo(avecFacture.totalPaye()));
        assertEquals(0, new BigDecimal("400.00").compareTo(avecFacture.resteDu()));
        assertEquals(0, new BigDecimal("400.00").compareTo(avecFacture.resteAPayer()));
    }

    @Test
    void lAdministrateurNAccedePasALaFacturation() {
        assertThrows(AccessDeniedException.class, () -> service(Sessions.avec(1, Role.ADMIN)).lister());
        assertEquals(List.of(), base.factures);
    }
}
