package ma.emsi.cabinet.repository.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.repository.mysql.patient.MySqlSuiviPatientRepository;

/**
 * Dossier médical lu sur la vraie base : Sara Alami (patient 1) a une consultation, une ordonnance et une facture
 * dans les données de démonstration. IGNORÉ si application.properties est absent ou MySQL arrêté.
 */
class SuiviPatientMySqlTest {

    private MySqlSuiviPatientRepository suivi;

    @BeforeEach
    void preparer() throws Exception {
        Path fichier = Path.of("application.properties");
        assumeTrue(Files.isRegularFile(fichier), "application.properties absent : test ignoré");
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(fichier)) {
            p.load(in);
        }
        DbConnection db = new DbConnection(p);
        try (Connection c = db.getConnection()) {
            assumeTrue(c.isValid(2), "MySQL non disponible : test ignoré");
        } catch (SQLException e) {
            assumeTrue(false, "MySQL non disponible : test ignoré");
        }
        suivi = new MySqlSuiviPatientRepository(db);
    }

    @Test
    void leDossierDeDemonstrationEstComplet() {
        var consultation = suivi.consultations(1).stream().filter(c -> c.actes() != null && c.actes().contains("Obturation"))
                .findFirst().orElseThrow();
        assertEquals("Dr Youssef Alami", consultation.medecin());
        assertEquals("Détartrage complet, Obturation composite (36)", consultation.actes());
        assertEquals(0, new BigDecimal("850.00").compareTo(consultation.total()));
        assertTrue(consultation.cloturee());

        var ordonnance = suivi.ordonnances(1).stream().filter(o -> o.numero().equals("ORD-DEMO-0001")).findFirst().orElseThrow();
        assertEquals("Paracétamol 1 g, Chlorhexidine 0,12 %", ordonnance.medicaments());
        assertTrue(suivi.certificats(1).stream().anyMatch(c -> c.numero().equals("CERT-DEMO-0001")
                && c.type().equals("Certificat de présence") && !c.annule()));
        var facture = suivi.factures(1).stream().filter(f -> f.total().compareTo(new BigDecimal("850")) == 0).findFirst().orElseThrow();
        assertTrue(facture.paye().compareTo(new BigDecimal("300")) >= 0);
    }

    @Test
    void unPatientSansHistoriqueDonneDesListesVides() {
        assertTrue(suivi.consultations(999_999).isEmpty());
        assertTrue(suivi.ordonnances(999_999).isEmpty());
        assertTrue(suivi.certificats(999_999).isEmpty());
        assertTrue(suivi.factures(999_999).isEmpty());
    }
}
