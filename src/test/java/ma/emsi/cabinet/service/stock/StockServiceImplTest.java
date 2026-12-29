package ma.emsi.cabinet.service.stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.dto.request.stock.EntreeStockRequest;
import ma.emsi.cabinet.dto.request.stock.FiltreStockRequest;
import ma.emsi.cabinet.dto.request.stock.ProduitRequest;
import ma.emsi.cabinet.dto.request.stock.SortieStockRequest;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.model.entity.stock.EtatStock;
import ma.emsi.cabinet.model.entity.stock.Mouvement;
import ma.emsi.cabinet.model.entity.stock.TypeMouvement;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.stock.StockServiceImpl;
import ma.emsi.cabinet.support.Sessions;
import ma.emsi.cabinet.support.TransactionsSansBase;

class StockServiceImplTest {

    private static final long SARA = 3;

    private StockEnMemoire base;
    private StockServiceImpl service;
    private final LocalDate aujourdhui = LocalDate.now();
    private long articaine;
    private long gants;

    @BeforeEach
    void preparer() {
        base = new StockEnMemoire();
        service = avec(Role.SECRETAIRE);
        articaine = service.creerProduit(new ProduitRequest("Articaïne 4 %", CategorieProduit.MEDICAMENT, "carpule",
                20, "Dépôt dentaire")).id();
        gants = service.creerProduit(new ProduitRequest("Gants nitrile M", CategorieProduit.CONSOMMABLE, "boîte",
                5, null)).id();
    }

    private StockServiceImpl avec(Role role) {
        return new StockServiceImpl(base, Sessions.avec(SARA, role), new TransactionsSansBase());
    }

    private ProduitDetailDto entree(long produit, int q, String lot, LocalDate peremption) {
        return service.entree(new EntreeStockRequest(produit, q, lot, peremption, null));
    }

    @Test
    void unProduitSansLotEstEnRupture() {
        ProduitStockDto p = service.detail(gants).produit();

        assertEquals(0, p.stockUtilisable());
        assertEquals(EtatStock.RUPTURE, p.etat());
    }

    @Test
    void uneEntreeCreeUnLotEtUneTraceSigneeParLUtilisateur() {
        ProduitDetailDto d = entree(articaine, 100, "AR-1", aujourdhui.plusMonths(8));

        assertEquals(100, d.produit().stockUtilisable());
        assertEquals(EtatStock.OK, d.produit().etat());
        assertEquals(1, d.lots().size());
        Mouvement m = base.mouvements.get(0);
        assertEquals(TypeMouvement.ENTREE, m.type());
        assertEquals("Livraison", m.motif());
        assertEquals(SARA, m.idUtilisateur());
    }

    @Test
    void uneNouvelleLivraisonDuMemeLotCompleteCeLot() {
        LocalDate date = aujourdhui.plusMonths(8);
        entree(articaine, 50, "AR-1", date);
        ProduitDetailDto d = entree(articaine, 30, "AR-1", date);

        assertEquals(1, d.lots().size());
        assertEquals(80, d.lots().get(0).quantite());
        assertEquals(2, base.mouvements.size());
    }

    @Test
    void laDateDePeremptionEstObligatoirePourUnMedicamentMaisPasPourDesGants() {
        assertThrows(ValidationException.class, () -> entree(articaine, 10, "X", null));
        assertEquals(10, entree(gants, 10, null, null).produit().stockUtilisable());
    }

    @Test
    void unLotDejaPerimeNePeutPasEntrer() {
        assertThrows(ValidationException.class, () -> entree(articaine, 10, "X", aujourdhui));
        assertThrows(ValidationException.class, () -> entree(articaine, 10, "X", aujourdhui.minusDays(1)));
        assertTrue(base.lots.isEmpty());
    }

    @Test
    void laSortiePrendDAbordLeLotQuiPerimeLePlusTot() {
        entree(articaine, 30, "TARD", aujourdhui.plusMonths(10));
        entree(articaine, 20, "TOT", aujourdhui.plusMonths(2));

        ProduitDetailDto d = service.sortie(new SortieStockRequest(articaine, 25, "Soins du matin"));

        assertEquals(25, d.produit().stockUtilisable());
        assertEquals(1, d.lots().size(), "le lot TOT est vide");
        assertEquals("TARD", d.lots().get(0).numero());
        assertEquals(25, d.lots().get(0).quantite());
        List<Mouvement> sorties = base.mouvements.stream().filter(m -> m.type() == TypeMouvement.SORTIE).toList();
        assertEquals(2, sorties.size(), "une trace par lot touché");
        assertEquals(20, sorties.get(0).quantite());
        assertEquals("TOT", sorties.get(0).numeroLot());
        assertEquals(5, sorties.get(1).quantite());
    }

    @Test
    void onNePeutPasSortirPlusQueLeStockUtilisableNiPuiserDansUnLotPerime() {
        base.lot(articaine, "VIEUX", aujourdhui.minusDays(3), 50);
        entree(articaine, 10, "OK", aujourdhui.plusMonths(6));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.sortie(new SortieStockRequest(articaine, 11, null)));
        assertTrue(e.getMessage().contains("10"), e.getMessage());
        assertTrue(e.getMessage().contains("périmés"), e.getMessage());
        assertEquals(50, base.lots.get(1L).quantite(), "rien n'a bougé");
    }

    @Test
    void lesLotsPerimesSeRetirentAvecUneTraceParLot() {
        base.lot(articaine, "V1", aujourdhui.minusDays(3), 4);
        base.lot(articaine, "V2", aujourdhui.minusDays(40), 6);
        entree(articaine, 30, "OK", aujourdhui.plusMonths(6));
        assertEquals(EtatStock.PERIME, service.detail(articaine).produit().etat());

        ProduitDetailDto d = service.retirerPerimes(articaine);

        assertEquals(0, d.produit().stockPerime());
        assertEquals(30, d.produit().stockUtilisable());
        assertEquals(2, base.mouvements.stream().filter(m -> m.type() == TypeMouvement.PERIME).count());
        assertThrows(ValidationException.class, () -> service.retirerPerimes(articaine), "plus rien à retirer");
    }

    @Test
    void lesAlertesSuiventLeSeuilEtLaPeremption() {
        entree(articaine, 20, "A", aujourdhui.plusMonths(6));               // seuil 20 atteint
        assertEquals(EtatStock.A_COMMANDER, service.detail(articaine).produit().etat());

        entree(articaine, 10, "B", aujourdhui.plusDays(StockServiceImpl.JOURS_ALERTE));
        ProduitStockDto p = service.detail(articaine).produit();
        assertEquals(EtatStock.PEREMPTION_PROCHE, p.etat());
        assertEquals(aujourdhui.plusDays(StockServiceImpl.JOURS_ALERTE), p.prochainePeremption());
    }

    @Test
    void lInventaireCompteLesAlertesEtFiltre() {
        entree(articaine, 100, "A", aujourdhui.plusMonths(6));
        service.creerProduit(new ProduitRequest("Composite A2", CategorieProduit.CONSOMMABLE, "seringue", 2, null));

        InventaireDto tout = service.inventaire(new FiltreStockRequest(null, null, false));
        assertEquals(3, tout.totalProduits());
        assertEquals(2, tout.ruptures());
        assertEquals(EtatStock.RUPTURE, tout.produits().get(0).etat(), "les alertes en premier");

        InventaireDto alertes = service.inventaire(new FiltreStockRequest(null, null, true));
        assertEquals(2, alertes.produits().size());
        assertEquals(3, alertes.totalProduits(), "les compteurs portent sur tous les produits");

        InventaireDto recherche = service.inventaire(new FiltreStockRequest("dépôt", CategorieProduit.MEDICAMENT, false));
        assertEquals(1, recherche.produits().size(), "recherche aussi dans le fournisseur");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, StockServiceImpl.QUANTITE_MAX + 1})
    void lesQuantitesHorsLimitesSontRefusees(int q) {
        assertThrows(ValidationException.class, () -> entree(gants, q, null, null));
        assertThrows(ValidationException.class, () -> service.sortie(new SortieStockRequest(gants, q, null)));
    }

    @Test
    void leNomDuProduitEstUniqueSansTenirCompteDesMajuscules() {
        assertThrows(ValidationException.class, () -> service.creerProduit(
                new ProduitRequest("ARTICAÏNE 4 %", CategorieProduit.MEDICAMENT, "carpule", 1, null)));
        ProduitStockDto renomme = service.modifierProduit(articaine,
                new ProduitRequest("Articaïne 4 %", CategorieProduit.MEDICAMENT, "carpule", 40, null));
        assertEquals(40, renomme.seuilAlerte(), "garder son propre nom est permis");
        assertNull(renomme.fournisseur());
    }

    @Test
    void lesChampsDuProduitSontVerifies() {
        assertThrows(ValidationException.class,
                () -> service.creerProduit(new ProduitRequest(" ", CategorieProduit.MATERIEL, "boîte", 1, null)));
        assertThrows(ValidationException.class,
                () -> service.creerProduit(new ProduitRequest("Fraises", null, "boîte", 1, null)));
        assertThrows(ValidationException.class,
                () -> service.creerProduit(new ProduitRequest("Fraises", CategorieProduit.MATERIEL, "", 1, null)));
        assertThrows(ValidationException.class,
                () -> service.creerProduit(new ProduitRequest("Fraises", CategorieProduit.MATERIEL, "boîte", -1, null)));
    }

    @Test
    void unProduitNeSeRetireQueQuandIlNEnResteRien() {
        entree(gants, 3, null, null);
        assertThrows(ValidationException.class, () -> service.desactiver(gants));

        service.sortie(new SortieStockRequest(gants, 3, null));
        service.desactiver(gants);

        assertFalse(base.produits.get(gants).actif());
        assertEquals(1, service.inventaire(null).totalProduits());
        assertThrows(ValidationException.class, () -> entree(gants, 1, null, null), "produit retiré");
    }

    @Test
    void lAdministrateurNeGerePasLeStock() {
        StockServiceImpl admin = avec(Role.ADMIN);
        assertThrows(AccessDeniedException.class, () -> admin.inventaire(null));
        assertThrows(AccessDeniedException.class,
                () -> admin.entree(new EntreeStockRequest(gants, 1, null, null, null)));
    }

    @Test
    void leMedecinPeutSortirDuStock() {
        entree(gants, 10, null, null);
        StockServiceImpl medecin = avec(Role.MEDECIN);
        assertEquals(9, medecin.sortie(new SortieStockRequest(gants, 1, null)).produit().stockUtilisable());
    }
}
