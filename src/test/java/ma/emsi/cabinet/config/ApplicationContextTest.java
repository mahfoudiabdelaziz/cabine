package ma.emsi.cabinet.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.fixtures.Garage;
import ma.emsi.cabinet.config.fixtures.Moteur;
import ma.emsi.cabinet.config.fixtures.MoteurElectrique;
import ma.emsi.cabinet.config.fixtures.Voiture;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.exception.ConfigurationException;
import ma.emsi.cabinet.service.api.utilisateur.AuthService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.impl.utilisateur.AuthServiceImpl;

/** Tests de l'IoC par Reflection : création, injection par constructeur, singletons et erreurs de configuration. */
class ApplicationContextTest {

    @Test
    void injecteLesDependancesParConstructeur() {
        ApplicationContext ctx = ApplicationContext.depuisClasspath("/context-ok.properties");
        Garage garage = ctx.getBean(Garage.class);
        assertTrue(garage.voiture().moteur() instanceof MoteurElectrique);   // Garage -> Voiture -> Moteur
        assertEquals("Garage central", garage.nom());                        // Properties injectées
    }

    @Test
    void chaqueObjetEstUnSingleton() {
        ApplicationContext ctx = ApplicationContext.depuisClasspath("/context-ok.properties");
        assertSame(ctx.getBean(Moteur.class), ctx.getBean(MoteurElectrique.class));
        assertSame(ctx.getBean(Voiture.class).moteur(), ctx.getBean(Garage.class).voiture().moteur());
        assertSame(ctx.getBean(Garage.class), ctx.getBean(Garage.class));
    }

    @Test
    void implementationManquanteSignaleeAuDemarrage() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-sans-moteur.properties"));
        assertTrue(e.getMessage().contains("Moteur"), e.getMessage());
    }

    @Test
    void dependanceCirculaireDetectee() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-cycle.properties"));
        assertTrue(e.getMessage().contains("circulaire"), e.getMessage());
    }

    @Test
    void classeInconnueSignalee() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-classe-inconnue.properties"));
        assertTrue(e.getMessage().contains("GarageInexistant"), e.getMessage());
        assertTrue(e.getMessage().contains("copie de application.properties.example"), e.getMessage());
    }

    @Test
    void deuxImplementationsPourUneInterfaceSignalees() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-ambigu.properties"));
        assertTrue(e.getMessage().contains("Plusieurs"), e.getMessage());
    }

    @Test
    void interfaceDeclareeAuLieuDUneClasseRefusee() {
        assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-interface.properties"));
    }

    @Test
    void plusieursConstructeursPublicsRefuses() {
        assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisClasspath("/context-deux-constructeurs.properties"));
    }

    @Test
    void fichierExterneAbsentSignale() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> ApplicationContext.depuisFichier(Path.of("introuvable", "application.properties")));
        assertTrue(e.getMessage().contains("application.properties"), e.getMessage());
    }

    /** Toutes les lignes du vrai fichier de configuration s'assemblent (aucune connexion MySQL n'est ouverte). */
    @Test
    void laVraieConfigurationDuProjetSAssemble() throws Exception {
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(Path.of("application.properties.example"))) {
            p.load(in);
        }
        ApplicationContext ctx = new ApplicationContext(p);
        assertNotNull(ctx.getBean(LoginController.class));
        assertTrue(ctx.getBean(AuthService.class) instanceof AuthServiceImpl);
        assertSame(ctx.getBean(SessionService.class), ctx.getBean(SessionService.class));
        assertTrue(ctx.getDeclarations().size() >= 7, "déclarations lues : " + ctx.getDeclarations().size());
    }
}
