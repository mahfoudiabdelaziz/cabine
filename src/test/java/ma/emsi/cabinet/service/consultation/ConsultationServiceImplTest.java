package ma.emsi.cabinet.service.consultation;

import static ma.emsi.cabinet.service.consultation.ReposEnMemoire.ALAMI;
import static ma.emsi.cabinet.service.consultation.ReposEnMemoire.BENNANI;
import static ma.emsi.cabinet.service.consultation.ReposEnMemoire.SECRETAIRE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.ConsultationUpdateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.service.impl.consultation.ConsultationServiceImpl;
import ma.emsi.cabinet.service.impl.consultation.ConsultationValidatorImpl;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;
import ma.emsi.cabinet.support.ConnexionEspion;
import ma.emsi.cabinet.support.Sessions;

/** Règles du module Consultations, testées sans base (faux repositories en mémoire). */
class ConsultationServiceImplTest {

    private final ReposEnMemoire base = new ReposEnMemoire();
    private final ConnexionEspion espion = new ConnexionEspion();

    private ConsultationServiceImpl service(long utilisateur, Role role) {
        return new ConsultationServiceImpl(base.consultationRepo, base.interventionRepo, base.acteRepo,
                base.lookupRepo, new ConsultationValidatorImpl(), new JdbcTransactionManager(espion.connexion()),
                Sessions.avec(utilisateur, role));
    }

    private ConsultationServiceImpl alami() {
        return service(ALAMI, Role.MEDECIN);
    }

    private static InterventionRequest ligne(long acte, String dent) {
        return new InterventionRequest(acte, dent, 1, null);
    }

    private static ConsultationCreateRequest demande(Long rdv, InterventionRequest... lignes) {
        return new ConsultationCreateRequest(1L, rdv, LocalDateTime.now().minusMinutes(10), "Douleur sur 46", List.of(lignes));
    }

    // ---------------------------------------------------------------- création

    @Test
    void creerEnregistreConsultationEtLignesEnUneTransactionAuNomDuMedecinConnecte() {
        ConsultationDetailsDto d = alami().creer(demande(null, ligne(1, null), ligne(4, "46")));

        assertEquals(StatutConsultation.BROUILLON, d.statut());
        assertEquals(ALAMI, d.medecinId());
        assertEquals("Youssef Alami", d.medecin());
        assertEquals(2, d.interventions().size());
        assertEquals(0, new BigDecimal("650.00").compareTo(d.total()));        // 200 + 450, calculé
        assertEquals(1, espion.commits());
    }

    @Test
    void uneLigneInvalideEmpecheToutEnregistrement() {
        ChampsInvalidesException e = assertThrows(ChampsInvalidesException.class,
                () -> alami().creer(demande(null, ligne(1, null), ligne(4, null))));   // acte localisé sans dent

        assertTrue(e.getErreurs().containsKey("ligne2.dent"), e.getErreurs().toString());
        assertTrue(base.consultations.isEmpty());
        assertTrue(base.interventions.isEmpty());
    }

    @Test
    void lePrixEtLeLibelleSontFigesDansLIntervention() {
        ConsultationDetailsDto d = alami().creer(demande(null, ligne(4, "36")));
        base.actes.get(4L).setPrixBase(new BigDecimal("999.00"));                 // nouveau tarif
        base.actes.get(4L).setLibelle("Obturation (nouveau nom)");

        ConsultationDetailsDto relue = alami().consulter(d.id());
        assertEquals(0, new BigDecimal("450.00").compareTo(relue.interventions().getFirst().prixUnitaire()));
        assertEquals("Obturation composite", relue.interventions().getFirst().libelleActe());
    }

    @Test
    void unPrixSaisiRemplaceLeTarifDuCatalogue() {
        ConsultationDetailsDto d = alami().creer(demande(null,
                new InterventionRequest(1L, null, 2, new BigDecimal("150.5"))));
        assertEquals(0, new BigDecimal("301.00").compareTo(d.total()));
        assertEquals(new BigDecimal("150.50"), d.interventions().getFirst().prixUnitaire());   // 2 décimales
    }

    @Test
    void unActeDesactiveEstRefuse() {
        ChampsInvalidesException e = assertThrows(ChampsInvalidesException.class,
                () -> alami().verifierIntervention(ligne(9, null)));
        assertTrue(e.getErreurs().containsKey("acte"));
    }

    // ---------------------------------------------------------------- droits

    @Test
    void laSecretaireNAPasAccesAuxConsultations() {
        ConsultationServiceImpl s = service(SECRETAIRE, Role.SECRETAIRE);
        assertThrows(AccessDeniedException.class, () -> s.historique(1L));
        assertThrows(AccessDeniedException.class, () -> s.creer(demande(null, ligne(1, null))));
    }

    @Test
    void unMedecinDesactivePendantSaSessionPerdLAcces() {
        base.medecinsActifs.put(ALAMI, false);
        assertThrows(AccessDeniedException.class, () -> alami().historique(1L));
    }

    @Test
    void seulLeMedecinAuteurModifieSaConsultation() {
        ConsultationDetailsDto d = alami().creer(demande(null, ligne(1, null)));
        ConsultationServiceImpl bennani = service(BENNANI, Role.MEDECIN);

        ServiceException e = assertThrows(ServiceException.class, () -> bennani.ajouterIntervention(d.id(), ligne(1, null)));
        assertTrue(e.getMessage().contains("Seul le médecin"));
        assertThrows(ServiceException.class, () -> bennani.cloturer(d.id()));
    }

    // ---------------------------------------------------------------- rendez-vous (RG-06)

    @Test
    void leRdvPasseEnCoursALaCreationPuisTermineALaCloture() {
        ConsultationDetailsDto d = alami().creer(demande(1L, ligne(1, null)));
        assertEquals("EN_COURS", base.statutRdv(1));
        assertEquals(1L, d.rdvId());

        alami().cloturer(d.id());
        assertEquals("TERMINE", base.statutRdv(1));
    }

    @Test
    void unRdvNeProduitQuUneConsultation() {
        alami().creer(demande(1L, ligne(1, null)));
        ChampsInvalidesException e = assertThrows(ChampsInvalidesException.class,
                () -> alami().creer(demande(1L, ligne(1, null))));
        assertTrue(e.getErreurs().containsKey("rdv"));
    }

    @Test
    void leRdvDoitEtreDuMemePatientDuMemeMedecinEtPatientArrive() {
        base.ajouterRdv(2, 2L, ALAMI, "ARRIVE");        // autre patient
        base.ajouterRdv(3, 1L, BENNANI, "ARRIVE");      // autre médecin
        base.ajouterRdv(4, 1L, ALAMI, "PLANIFIE");      // patient pas encore arrivé

        assertTrue(assertThrows(ChampsInvalidesException.class, () -> alami().creer(demande(2L, ligne(1, null))))
                .getMessage().contains("autre patient"));
        assertTrue(assertThrows(ChampsInvalidesException.class, () -> alami().creer(demande(3L, ligne(1, null))))
                .getMessage().contains("autre médecin"));
        assertTrue(assertThrows(ChampsInvalidesException.class, () -> alami().creer(demande(4L, ligne(1, null))))
                .getMessage().contains("ARRIVÉ"));
        assertEquals("PLANIFIE", base.statutRdv(4));
        assertTrue(base.consultations.isEmpty());
    }

    @Test
    void lesRdvProposesSontCeuxDuMedecinConnecte() {
        base.ajouterRdv(3, 1L, BENNANI, "ARRIVE");
        assertEquals(List.of(1L), alami().listerRdvDisponibles(1L).stream().map(r -> r.id()).toList());
    }

    // ---------------------------------------------------------------- modification et clôture (BF-21)

    @Test
    void modifierPuisRetirerUneLigneDUneConsultationEnCours() {
        ConsultationDetailsDto d = alami().creer(demande(null, ligne(1, null), ligne(4, "46")));
        LocalDateTime nouvelleDate = LocalDateTime.now().minusHours(1).withSecond(0).withNano(0);

        ConsultationDetailsDto m = alami().modifier(new ConsultationUpdateRequest(d.id(), nouvelleDate, "  Pulpite 46  "));
        assertEquals("Pulpite 46", m.observation());
        assertEquals(nouvelleDate, m.dateConsultation());

        ConsultationDetailsDto r = alami().supprimerIntervention(d.id(), d.interventions().getFirst().id());
        assertEquals(1, r.interventions().size());
        assertEquals(0, new BigDecimal("450.00").compareTo(r.total()));
    }

    @Test
    void clotureRefuseeSansActeEtConsultationClotureeFigee() {
        ConsultationDetailsDto vide = alami().creer(demande(null));
        assertTrue(assertThrows(ServiceException.class, () -> alami().cloturer(vide.id()))
                .getMessage().contains("au moins un acte"));

        ConsultationDetailsDto d = alami().creer(demande(null, ligne(1, null)));
        ConsultationDetailsDto c = alami().cloturer(d.id());
        assertEquals(StatutConsultation.VALIDEE, c.statut());
        assertThrows(ServiceException.class, () -> alami().ajouterIntervention(d.id(), ligne(1, null)));
        assertThrows(ServiceException.class, () -> alami().modifier(
                new ConsultationUpdateRequest(d.id(), LocalDateTime.now().minusMinutes(1), "x")));
        assertThrows(ServiceException.class, () -> alami().cloturer(d.id()));
    }

    @Test
    void historiqueDuPlusRecentAuPlusAncienAvecNombreDActesEtTotal() {
        alami().creer(new ConsultationCreateRequest(1L, null, LocalDateTime.now().minusDays(3), null, List.of(ligne(1, null))));
        alami().creer(demande(null, ligne(1, null), ligne(4, "11")));

        var h = alami().historique(1L);
        assertEquals(2, h.size());
        assertEquals(2, h.getFirst().nombreActes());
        assertEquals(0, new BigDecimal("650.00").compareTo(h.getFirst().total()));
        assertTrue(alami().historique(2L).isEmpty());
        assertEquals("Youssef Alami", h.getFirst().medecin());
    }

    @Test
    void dateDansLeFuturEtDossierInconnuRefuses() {
        var futur = new ConsultationCreateRequest(1L, null, LocalDateTime.now().plusDays(1), null, List.of());
        assertTrue(assertThrows(ChampsInvalidesException.class, () -> alami().creer(futur)).getErreurs().containsKey("date"));
        var inconnu = new ConsultationCreateRequest(77L, null, LocalDateTime.now(), null, List.of());
        assertTrue(assertThrows(ChampsInvalidesException.class, () -> alami().creer(inconnu)).getErreurs().containsKey("dossier"));
    }

    @Test
    void modifierEtCloturerEnUneSeuleTransaction() {
        ConsultationDetailsDto vide = alami().creer(demande(null));
        assertThrows(ServiceException.class, () -> alami().modifierEtCloturer(
                new ConsultationUpdateRequest(vide.id(), LocalDateTime.now().minusMinutes(1), "Ne doit pas être gardée")));
        assertEquals("Douleur sur 46", alami().consulter(vide.id()).observation());   // rien n'est écrit

        ConsultationDetailsDto d = alami().creer(demande(1L, ligne(1, null)));
        ConsultationDetailsDto c = alami().modifierEtCloturer(
                new ConsultationUpdateRequest(d.id(), LocalDateTime.now().minusMinutes(1), "Pulpite traitée"));
        assertEquals(StatutConsultation.VALIDEE, c.statut());
        assertEquals("Pulpite traitée", c.observation());
        assertEquals("TERMINE", base.statutRdv(1));
    }
}
