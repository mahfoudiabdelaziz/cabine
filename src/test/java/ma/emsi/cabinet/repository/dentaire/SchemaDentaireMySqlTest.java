package ma.emsi.cabinet.repository.dentaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Test d'intégration avec la vraie base (schema.sql chargé), assemblée comme l'application.
 * IGNORÉ si application.properties est absent ou MySQL arrêté. Il efface à la fin ce qu'il a noté sur la dent 47.
 */
class SchemaDentaireMySqlTest {

    private static final int DENT_DE_TEST = 47;

    private ApplicationContext contexte;
    private SchemaDentaireController controller;
    private Long patientTeste;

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
        controller = contexte.getBean(SchemaDentaireController.class);
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (patientTeste == null) {
            return;
        }
        try (Connection c = connexion()) {
            for (String table : List.of("faces_dent", "dents_patient")) {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM " + table + " WHERE id_patient = ? AND dent = ?")) {
                    ps.setLong(1, patientTeste);
                    ps.setInt(2, DENT_DE_TEST);
                    ps.executeUpdate();
                }
            }
        }
    }

    private Connection connexion() throws Exception {
        return DriverManager.getConnection(contexte.getPropriete("dataSource.url"),
                contexte.getPropriete("dataSource.user"), contexte.getPropriete("dataSource.pass"));
    }

    @Test
    void parcoursCompletSurLaVraieBase() {
        List<PatientDentaireDto> patients = controller.patients("Badri");
        assertFalse(patients.isEmpty());
        patientTeste = patients.get(0).id();

        SchemaDentaireDto schema = controller.schema(patientTeste);
        assertEquals(32, schema.dents().size());

        DentDto d = controller.changerEtatFace(patientTeste, DENT_DE_TEST, Face.MESIALE, EtatFace.CARIE, "Test JUnit");
        assertEquals(EtatFace.CARIE, d.face(Face.MESIALE).etat());
        assertEquals("Dr Youssef Alami", d.face(Face.MESIALE).medecin());
        d = controller.changerEtatFace(patientTeste, DENT_DE_TEST, Face.MESIALE, EtatFace.OBTURATION, null);
        assertEquals(EtatFace.OBTURATION, d.face(Face.MESIALE).etat());

        d = controller.changerEtatDent(patientTeste, DENT_DE_TEST, EtatDent.ABSENTE, "Test JUnit");
        assertEquals(EtatDent.ABSENTE, d.etat());
        assertFalse(d.aDesLesions(), "les faces d'une dent absente sont effacées");
    }

    @Test
    void leDossierMedicalMeneAuSchemaDuPatient() {
        SchemaDentaireDto s = controller.schemaDuDossier(1);
        assertEquals(32, s.dents().size());
        assertTrue(s.dent(36).nombreActes() >= 1, "l'obturation de la consultation 1 est comptée");
    }

    @Test
    void lHistoriqueLitLesActesDeLaConsultationDeDemonstration() {
        List<PatientDentaireDto> patients = controller.patients("Alami");
        assumeTrue(!patients.isEmpty(), "patient de démonstration absent");
        List<ActeDentDto> historique = controller.historique(patients.get(0).id(), 36);
        assertTrue(historique.stream().anyMatch(a -> a.libelle().equals("Obturation composite")),
                historique.toString());
    }
}
