package ma.emsi.cabinet.repository.rappel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.rappel.RappelController;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Test d'intégration avec la vraie base (schema.sql chargé), assemblée comme l'application.
 * IGNORÉ si application.properties est absent ou MySQL arrêté. Il efface à la fin les rappels qu'il a créés.
 */
class RappelMySqlTest {

    private ApplicationContext contexte;
    private RappelController controller;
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
                new UtilisateurDetailsDto(3, "sara", "Sara Idrissi", Role.SECRETAIRE, true));
        controller = contexte.getBean(RappelController.class);
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (crees.isEmpty()) {
            return;
        }
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("DELETE FROM rappels WHERE id_rappel = ?")) {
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
    void parcoursCompletSurLaVraieBase() {
        List<RendezVousRappelDto> demain = controller.aRappeler(null);
        assumeTrue(!demain.isEmpty(), "pas de rendez-vous de démonstration demain");
        assertTrue(demain.stream().anyMatch(RendezVousRappelDto::dejaRappele), "le rappel de démonstration est lu");

        RendezVousRappelDto libre = demain.stream().filter(r -> !r.dejaRappele() && r.portableValide())
                .findFirst().orElseThrow();
        RappelDto sms = controller.envoyer(libre.idRdv(), Canal.SMS, null, false);
        crees.add(sms.idRappel());
        assertEquals(StatutRappel.ENVOYE, sms.statut());
        assertTrue(sms.detail().startsWith("SIMU-"), sms.detail());

        assertThrows(ValidationException.class, () -> controller.envoyer(libre.idRdv(), Canal.WHATSAPP, null, false));
        RappelDto whatsapp = controller.envoyer(libre.idRdv(), Canal.WHATSAPP, null, true);
        crees.add(whatsapp.idRappel());
        assertNotNull(whatsapp.lienWhatsApp());

        RendezVousRappelDto relu = controller.aRappeler(null).stream()
                .filter(r -> r.idRdv() == libre.idRdv()).findFirst().orElseThrow();
        assertTrue(relu.dernierRappel().startsWith("WhatsApp"), relu.dernierRappel());
        assertTrue(relu.dernierRappel().contains("Sara Idrissi"), relu.dernierRappel());
        assertFalse(controller.modeleParDefaut().isBlank());
    }
}
