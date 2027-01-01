package ma.emsi.cabinet.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Une base à jour contient toutes les tables de schema.sql ; une base d'une autre version est signalée. */
class VerificationBaseMySqlTest {

    @Test
    void toutesLesTablesDuSchemaSontConnues() throws Exception {
        Set<String> tables = VerificationBase.tablesDuSchema();
        assertTrue(tables.containsAll(List.of("utilisateur", "patients", "rendez_vous", "consultation", "factures",
                "ordonnances", "certificats", "stock_produits", "cabinet", "notifications")), tables.toString());
    }

    @Test
    void laBaseDuProjetEstAJour() throws Exception {
        Path fichier = Path.of("application.properties");
        assumeTrue(Files.isRegularFile(fichier), "application.properties absent : test ignoré");
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(fichier)) {
            p.load(in);
        }
        DbConnection db = new DbConnection(p);
        try (Connection c = db.getConnection()) {
            assumeTrue(c.isValid(2), "MySQL non disponible : test ignoré");
        } catch (java.sql.SQLException e) {
            assumeTrue(false, "MySQL non disponible : test ignoré");
        }
        assertEquals(List.of(), new VerificationBase(db).tablesManquantes());
    }
}
