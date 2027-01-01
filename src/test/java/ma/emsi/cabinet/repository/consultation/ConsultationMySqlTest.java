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
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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
import ma.emsi.cabinet.repository.jdbc.JdbcUtil;
import ma.emsi.cabinet.service.api.consultation.ConsultationService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;

/**
 * Test d'intégration avec la vraie base Docker (schema.sql chargé), assemblée comme l'application
 * (ApplicationContext + application.properties). IGNORÉ si application.properties est absent ou MySQL arrêté.
 * Chaque test a sa propre file et son propre dossier, indépendants des données de démonstration.
 */
class ConsultationMySqlTest {

    private ApplicationContext contexte;
    private Connection connexion;
    private long medecinId;
    private long patientId;
    private long dossierId;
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
        // Une autre file peut déjà contenir un patient prioritaire ou une consultation en cours.
        // Le médecin de test n'a pas de mot de passe utilisable. La session est injectée.
        String login = "test.rdv." + UUID.randomUUID();
        medecinId = inserer("""
                INSERT INTO utilisateur (login, mot_de_passe, nom_complet, role, actif)
                VALUES (?, ?, 'Dr Test Agenda', 'MEDECIN', TRUE)
                """, login, "!".repeat(60));
        patientId = inserer("INSERT INTO patients (nom, prenom) VALUES ('Test', 'Agenda')");
        dossierId = inserer("INSERT INTO dossiers_medicaux (numero_dossier, id_patient) VALUES (?, ?)",
                "TEST-RDV-" + patientId, patientId);
        rdvId = inserer("""
                INSERT INTO rendez_vous (id_patient, id_medecin, debut, fin, statut, heure_arrivee)
                VALUES (?, ?, NOW(), NOW() + INTERVAL 30 MINUTE, 'ARRIVE', NOW())
                """, patientId, medecinId);
        contexte.getBean(SessionService.class).ouvrir(
                new UtilisateurDetailsDto(medecinId, login, "Dr Test Agenda", Role.MEDECIN, true));
    }

    private long inserer(String sql, Object... parametres) throws SQLException {
        try (PreparedStatement ps = JdbcUtil.prepareStatement(connexion, sql, true, parametres)) {
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                if (!k.next()) throw new SQLException("Identifiant de test manquant");
                return k.getLong(1);
            }
        }
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (rdvId != 0) {
            executer("DELETE i FROM intervention i JOIN consultation c ON c.id = i.consultation_id WHERE c.rdv_id = " + rdvId);
            executer("DELETE FROM consultation WHERE rdv_id = " + rdvId);
            executer("DELETE FROM rendez_vous WHERE id_rdv = " + rdvId);
        }
        if (dossierId != 0) executer("DELETE FROM dossiers_medicaux WHERE id_dossier = " + dossierId);
        if (patientId != 0) executer("DELETE FROM patients WHERE id_patient = " + patientId);
        if (medecinId != 0) executer("DELETE FROM utilisateur WHERE id = " + medecinId);
    }

    @Test
    void parcoursCompletSurLaVraieBase() throws Exception {
        ConsultationService service = contexte.getBean(ConsultationService.class);

        assertTrue(service.listerRdvDisponibles(dossierId).stream().anyMatch(r -> r.id() == rdvId));
        ConsultationDetailsDto d = service.creer(new ConsultationCreateRequest(dossierId, rdvId,
                LocalDateTime.now().minusMinutes(5).withNano(0), "Contrôle annuel", List.of(
                        new InterventionRequest(1L, null, 1, null),
                        new InterventionRequest(4L, "26", 1, new BigDecimal("420")))));

        assertEquals(StatutConsultation.BROUILLON, d.statut());
        assertEquals(0, new BigDecimal("620.00").compareTo(d.total()));
        assertEquals("EN_COURS", statutRdv());
        assertTrue(service.listerRdvDisponibles(dossierId).stream().noneMatch(r -> r.id() == rdvId));

        ConsultationDetailsDto c = service.cloturer(d.id());
        assertEquals(StatutConsultation.VALIDEE, c.statut());
        assertNotNull(c.dateValidation());
        assertEquals("TERMINE", statutRdv());
        assertEquals(StatutConsultation.VALIDEE, service.historique(dossierId).getFirst().statut());
    }

    @Test
    void uneArriveeSansHeureNePermetPasDeDemarrerUneConsultation() throws Exception {
        executer("UPDATE rendez_vous SET heure_arrivee = NULL WHERE id_rdv = " + rdvId);
        ConsultationService service = contexte.getBean(ConsultationService.class);
        assertTrue(service.listerRdvDisponibles(dossierId).isEmpty());
        var demande = new ConsultationCreateRequest(dossierId, rdvId,
                LocalDateTime.now().minusMinutes(5), "Contrôle", List.of());
        ChampsInvalidesException erreur = assertThrows(ChampsInvalidesException.class, () -> service.creer(demande));
        assertTrue(erreur.getErreurs().containsKey("rdv"));
        assertEquals("ARRIVE", statutRdv());
        assertTrue(service.historique(dossierId).isEmpty());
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
        c.setDossierId(dossierId);
        c.setMedecinId(medecinId);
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
