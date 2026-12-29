package ma.emsi.cabinet.repository.certificat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.certificat.CertificatController;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Test d'intégration avec la vraie base (schema.sql chargé), assemblée comme l'application
 * (ApplicationContext + application.properties). IGNORÉ si application.properties est absent ou MySQL arrêté.
 * Il supprime à la fin les certificats qu'il a créés.
 */
class CertificatMySqlTest {

    private ApplicationContext contexte;
    private CertificatController controller;
    private final List<Long> crees = new ArrayList<>();

    @BeforeEach
    void preparer() {
        Path fichier = Path.of("application.properties");
        assumeTrue(Files.isRegularFile(fichier), "application.properties absent : test ignoré");
        try {
            contexte = ApplicationContext.depuisFichier(fichier);
            try (Connection c = connexion()) {
                assumeTrue(c.isValid(2), "MySQL non disponible : test ignoré");
            }
        } catch (Exception e) {
            assumeTrue(false, "MySQL non disponible : test ignoré (" + e.getMessage() + ")");
        }
        contexte.getBean(SessionService.class).ouvrir(
                new UtilisateurDetailsDto(2, "dr.alami", "Dr Youssef Alami", Role.MEDECIN, true));
        controller = contexte.getBean(CertificatController.class);
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (crees.isEmpty()) {
            return;
        }
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("DELETE FROM certificats WHERE id_certificat = ?")) {
            for (long id : crees) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        }
    }

    private Connection connexion() throws Exception {
        return DriverManager.getConnection(contexte.getPropriete("dataSource.url"),
                contexte.getPropriete("dataSource.user"), contexte.getPropriete("dataSource.pass"));
    }

    @Test
    void parcoursCompletSurLaVraieBase() throws Exception {
        List<PatientOptionDto> patients = controller.patients("Badri");
        assertFalse(patients.isEmpty());
        long patient = patients.get(0).id();
        LocalDate aujourdhui = LocalDate.now();

        CertificatDto repos = controller.creer(patient, null, TypeCertificat.REPOS, aujourdhui, 3, "Après extraction.");
        crees.add(repos.id());
        assertEquals("Dr Youssef Alami", repos.nomMedecin());
        assertEquals(aujourdhui.plusDays(2), repos.dateFin());

        CertificatDto relu = controller.detail(repos.id());
        assertEquals(repos.numero(), relu.numero());
        assertEquals(3, relu.nombreJours().intValue());
        assertEquals("Après extraction.", relu.observations());
        assertEquals(patients.get(0).nomComplet(), relu.nomPatient());

        List<CertificatDto> trouves = controller.lister(aujourdhui, aujourdhui, repos.numero());
        assertEquals(1, trouves.size());

        CertificatDto annule = controller.annuler(repos.id(), "Test d'intégration");
        assertTrue(annule.annule());
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT statut, motif_annulation FROM certificats WHERE id_certificat = ?")) {
            ps.setLong(1, repos.id());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("ANNULE", rs.getString(1));
                assertEquals("Test d'intégration", rs.getString(2));
            }
        }
    }

    @Test
    void certificatDePresenceRelieAUneConsultation() {
        for (PatientOptionDto p : controller.patients(null)) {
            List<ConsultationOptionDto> consultations = controller.consultations(p.id());
            if (consultations.isEmpty()) {
                continue;
            }
            CertificatDto c = controller.creer(p.id(), consultations.get(0).id(), TypeCertificat.PRESENCE,
                    null, null, null);
            crees.add(c.id());
            CertificatDto relu = controller.detail(c.id());
            assertEquals(consultations.get(0).date(), relu.dateConsultation());
            assertNull(relu.dateDebut());
            return;
        }
        assumeTrue(false, "aucune consultation dans la base : test ignoré");
    }
}
