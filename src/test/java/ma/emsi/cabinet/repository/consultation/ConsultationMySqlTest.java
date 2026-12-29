package ma.emsi.cabinet.repository.consultation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.dto.request.consultation.ConsultationCreateRequest;
import ma.emsi.cabinet.dto.request.consultation.InterventionRequest;
import ma.emsi.cabinet.dto.response.consultation.ConsultationDetailsDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.model.entity.consultation.Consultation;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.StatutConsultation;
import ma.emsi.cabinet.repository.api.consultation.ConsultationLookupRepo;
import ma.emsi.cabinet.repository.api.consultation.ConsultationRepo;
import ma.emsi.cabinet.service.api.consultation.ConsultationService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;

/**
 * Test d'intégration avec la vraie base Docker (schema.sql chargé), assemblée comme l'application
 * (ApplicationContext + application.properties). IGNORÉ si application.properties est absent ou MySQL arrêté.
 * Il crée son propre rendez-vous et supprime ce qu'il a créé à la fin.
 */
class ConsultationMySqlTest {

    private ApplicationContext contexte;
    private Connection connexion;
    private long rdvId;

    @BeforeEach
    void preparer() throws Exception {
        Path fichier = Path.of("application.properties");
        assumeTrue(Files.isRegularFile(fichier), "application.properties absent : test ignoré");
        try {
            contexte = ApplicationContext.depuisFichier(fichier);
            connexion = contexte.getBean(Connection.class);
            assumeTrue(connexion.isValid(2), "MySQL non disponible : test ignoré");
        } catch (Exception e) {
            assumeTrue(false, "MySQL non disponible : test ignoré (" + e.getMessage() + ")");
        }
        // Dr Alami (id 2) connecté ; RDV du patient 2 (dossier 2), patient arrivé
        contexte.getBean(SessionService.class).ouvrir(
                new UtilisateurDetailsDto(2, "dr.alami", "Dr Youssef Alami", Role.MEDECIN, true));
        try (PreparedStatement ps = connexion.prepareStatement(
                "INSERT INTO rendez_vous (id_patient, id_medecin, debut, fin, statut) VALUES (2, 2, NOW(), NOW() + INTERVAL 30 MINUTE, 'ARRIVE')",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                rdvId = k.getLong(1);
            }
        }
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (connexion == null || rdvId == 0) {
            return;
        }
        executer("DELETE i FROM intervention i JOIN consultation c ON c.id = i.consultation_id WHERE c.rdv_id = " + rdvId);
        executer("DELETE FROM consultation WHERE rdv_id = " + rdvId);
        executer("DELETE FROM rendez_vous WHERE id_rdv = " + rdvId);
    }

    @Test
    void parcoursCompletSurLaVraieBase() throws Exception {
        ConsultationService service = contexte.getBean(ConsultationService.class);

        assertTrue(service.listerRdvDisponibles(2L).stream().anyMatch(r -> r.id() == rdvId));
        ConsultationDetailsDto d = service.creer(new ConsultationCreateRequest(2L, rdvId,
                LocalDateTime.now().minusMinutes(5).withNano(0), "Contrôle annuel", List.of(
                        new InterventionRequest(1L, null, 1, null),
                        new InterventionRequest(4L, "26", 1, new BigDecimal("420")))));

        assertEquals(StatutConsultation.BROUILLON, d.statut());
        assertEquals(0, new BigDecimal("620.00").compareTo(d.total()));
        assertEquals("EN_COURS", statutRdv());
        assertTrue(service.listerRdvDisponibles(2L).stream().noneMatch(r -> r.id() == rdvId));

        ConsultationDetailsDto c = service.cloturer(d.id());
        assertEquals(StatutConsultation.VALIDEE, c.statut());
        assertNotNull(c.dateValidation());
        assertEquals("TERMINE", statutRdv());
        assertEquals(StatutConsultation.VALIDEE, service.historique(2L).getFirst().statut());
    }

    @Test
    void laBaseRefuseUnDeuxiemeLienVersLeMemeRdv() {
        ConsultationRepo repo = contexte.getBean(ConsultationRepo.class);
        repo.save(consultation());
        assertThrows(DuplicateEntryException.class, () -> repo.save(consultation()));   // UNIQUE (rdv_id), erreur 1062
    }

    @Test
    void uneErreurDansLaTransactionAnnuleTout() throws Exception {
        JdbcTransactionManager tx = contexte.getBean(JdbcTransactionManager.class);
        ConsultationLookupRepo lookup = contexte.getBean(ConsultationLookupRepo.class);

        assertThrows(ServiceException.class, () -> tx.execute(() -> {
            assertTrue(lookup.changerStatutRdv(rdvId, "ARRIVE", "EN_COURS"));
            contexte.getBean(ConsultationRepo.class).save(consultation());
            throw new ServiceException("Erreur simulée après les écritures");
        }));

        assertEquals("ARRIVE", statutRdv());                                          // rollback
        assertTrue(connexion.getAutoCommit());                                        // auto-commit restauré
        try (ResultSet rs = connexion.createStatement().executeQuery(
                "SELECT COUNT(*) FROM consultation WHERE rdv_id = " + rdvId)) {
            rs.next();
            assertEquals(0, rs.getInt(1));
        }
    }

    private Consultation consultation() {
        Consultation c = new Consultation();
        c.setDossierId(2L);
        c.setMedecinId(2L);
        c.setRdvId(rdvId);
        c.setDateConsultation(LocalDateTime.now().withNano(0));
        return c;
    }

    private String statutRdv() throws Exception {
        try (ResultSet rs = connexion.createStatement().executeQuery(
                "SELECT statut FROM rendez_vous WHERE id_rdv = " + rdvId)) {
            rs.next();
            return rs.getString(1);
        }
    }

    private void executer(String sql) throws Exception {
        try (Statement s = connexion.createStatement()) {
            s.executeUpdate(sql);
        }
    }
}
