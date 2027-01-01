package ma.emsi.cabinet.repository.utilisateur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.DbConnection;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.mysql.utilisateur.MySqlUtilisateurRepository;

/**
 * Test d'intégration avec la vraie base Docker (schema.sql chargé).
 * Il est IGNORÉ automatiquement si application.properties est absent ou si MySQL est arrêté.
 */
class MySqlUtilisateurRepositoryTest {

    private static DbConnection connexionOuNull() {
        try {
            Path fichier = Path.of("application.properties");
            if (!Files.isRegularFile(fichier)) {
                return null;
            }
            Properties p = new Properties();
            try (var in = Files.newBufferedReader(fichier)) {
                p.load(in);
            }
            DbConnection db = new DbConnection(p);
            try (Connection c = db.getConnection()) {
                return c.isValid(2) ? db : null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    @Test
    void lectureDuCompteAdminEtCycleCreationModification() {
        DbConnection db = connexionOuNull();
        assumeTrue(db != null, "MySQL non disponible : test ignoré");
        MySqlUtilisateurRepository repo = new MySqlUtilisateurRepository(db);

        Utilisateur admin = repo.findByLogin("admin").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(60, admin.getMotDePasse().length());

        String login = "test." + System.nanoTime() % 1_000_000;
        Utilisateur u = new Utilisateur(login, "$2a$10$" + "x".repeat(53), "Test JUnit", Role.SECRETAIRE);
        repo.save(u);
        assertTrue(u.getId() > 0);
        u.setNomComplet("Test JUnit modifié");
        repo.update(u);
        assertEquals("Test JUnit modifié", repo.findById(u.getId()).orElseThrow().getNomComplet());
        repo.deleteById(u.getId());
        assertTrue(repo.findById(u.getId()).isEmpty());
    }
}
