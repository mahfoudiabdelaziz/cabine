package ma.emsi.cabinet.repository.stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.model.entity.stock.EtatStock;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Test d'intégration avec la vraie base (schema.sql chargé), assemblée comme l'application.
 * IGNORÉ si application.properties est absent ou MySQL arrêté. Il efface à la fin le produit qu'il a créé.
 */
class StockMySqlTest {

    private ApplicationContext contexte;
    private StockController controller;
    private Long produitCree;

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
        controller = contexte.getBean(StockController.class);
    }

    @AfterEach
    void nettoyer() throws Exception {
        if (produitCree == null) {
            return;
        }
        try (Connection c = connexion()) {
            for (String table : new String[] {"stock_mouvements", "stock_lots", "stock_produits"}) {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM " + table + " WHERE id_produit = ?")) {
                    ps.setLong(1, produitCree);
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
    void lesDonneesDeDemonstrationMontrentChaqueAlerte() {
        InventaireDto inv = controller.inventaire(null, null, false);
        assumeTrue(inv.totalProduits() >= 8, "données de démonstration absentes");
        assertTrue(inv.ruptures() >= 1);
        assertTrue(inv.aCommander() >= 1);
        assertTrue(inv.peremptionsProches() >= 1);
        assertTrue(inv.perimes() >= 1);
    }

    @Test
    void parcoursCompletSurLaVraieBase() {
        ProduitStockDto p = controller.creerProduit("Produit de test JUnit " + System.nanoTime(),
                CategorieProduit.MEDICAMENT, "boîte", 2, "Test");
        produitCree = p.id();
        assertEquals(EtatStock.RUPTURE, p.etat());

        controller.entree(p.id(), 5, "T-2", LocalDate.now().plusMonths(9), null);
        ProduitDetailDto d = controller.entree(p.id(), 4, "T-1", LocalDate.now().plusMonths(3), null);
        assertEquals(9, d.produit().stockUtilisable());
        assertEquals("T-1", d.lots().get(0).numero(), "péremption la plus proche d'abord");

        d = controller.sortie(p.id(), 6, "Test JUnit");
        assertEquals(3, d.produit().stockUtilisable());
        assertEquals(1, d.lots().size());
        assertEquals("T-2", d.lots().get(0).numero());
        assertEquals(4, d.mouvements().size(), "2 entrées + 2 sorties (une par lot)");
        assertEquals("Sara Idrissi", d.mouvements().get(0).utilisateur());
    }
}
