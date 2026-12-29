package ma.emsi.cabinet.service.impl.stock;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.stock.EntreeStockRequest;
import ma.emsi.cabinet.dto.request.stock.FiltreStockRequest;
import ma.emsi.cabinet.dto.request.stock.ProduitRequest;
import ma.emsi.cabinet.dto.request.stock.SortieStockRequest;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.LotDto;
import ma.emsi.cabinet.dto.response.stock.MouvementDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.stock.EtatStock;
import ma.emsi.cabinet.model.entity.stock.Lot;
import ma.emsi.cabinet.model.entity.stock.Mouvement;
import ma.emsi.cabinet.model.entity.stock.Produit;
import ma.emsi.cabinet.model.entity.stock.TypeMouvement;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.stock.StockRepository;
import ma.emsi.cabinet.service.api.stock.StockService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/**
 * Règles du stock (Abdelaziz).
 * <ul>
 *   <li>Médecin et secrétaire ; chaque mouvement est daté et signé par l'utilisateur connecté.</li>
 *   <li>Le stock est tenu par lot. Date de péremption obligatoire pour un médicament ; un lot déjà périmé
 *       ne peut pas entrer.</li>
 *   <li>Sortie « premier périmé, premier sorti » : on prend d'abord dans le lot qui périme le plus tôt,
 *       jamais dans un lot périmé ; impossible de sortir plus que le stock utilisable.</li>
 *   <li>Les lots périmés se retirent par une action dédiée, tracée lot par lot.</li>
 *   <li>Alertes : rupture, lot périmé, stock au seuil (à commander), péremption dans moins de
 *       {@value #JOURS_ALERTE} jours.</li>
 *   <li>Quantités de 1 à {@value #QUANTITE_MAX} ; nom de produit unique ; pas de suppression : un produit
 *       épuisé peut être retiré de la liste.</li>
 * </ul>
 */
public class StockServiceImpl implements StockService {

    public static final int JOURS_ALERTE = 30;
    public static final int QUANTITE_MAX = 10_000;
    private static final int MOUVEMENTS_AFFICHES = 50;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final StockRepository stock;
    private final SessionService session;
    private final TransactionManager transactions;

    public StockServiceImpl(StockRepository stock, SessionService session, TransactionManager transactions) {
        this.stock = stock;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public InventaireDto inventaire(FiltreStockRequest filtre) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        LocalDate aujourdhui = LocalDate.now();
        Map<Long, List<Lot>> lots = new HashMap<>();
        for (Lot l : stock.lotsEnStock()) {
            lots.computeIfAbsent(l.idProduit(), k -> new java.util.ArrayList<>()).add(l);
        }
        List<ProduitStockDto> tous = stock.produitsActifs().stream()
                .map(p -> calculer(p, lots.getOrDefault(p.id(), List.of()), aujourdhui))
                .sorted(Comparator.comparing(ProduitStockDto::etat).thenComparing(ProduitStockDto::nom,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        String texte = filtre == null || filtre.recherche() == null ? "" : filtre.recherche().strip()
                .toLowerCase(Locale.ROOT);
        List<ProduitStockDto> affiches = tous.stream()
                .filter(p -> texte.isEmpty() || p.nom().toLowerCase(Locale.ROOT).contains(texte)
                        || p.fournisseur() != null && p.fournisseur().toLowerCase(Locale.ROOT).contains(texte))
                .filter(p -> filtre == null || filtre.categorie() == null || p.categorie() == filtre.categorie())
                .filter(p -> filtre == null || !filtre.alertesSeulement() || p.etat().alerte())
                .toList();
        return new InventaireDto(affiches, tous.size(), compter(tous, EtatStock.RUPTURE),
                compter(tous, EtatStock.A_COMMANDER), compter(tous, EtatStock.PEREMPTION_PROCHE),
                compter(tous, EtatStock.PERIME));
    }

    @Override
    public ProduitDetailDto detail(long idProduit) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        return detailDe(produit(idProduit));
    }

    @Override
    public ProduitStockDto creerProduit(ProduitRequest r) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        Produit p = valider(r, null);
        long id = stock.saveProduit(p);
        return calculer(p.avecId(id), List.of(), LocalDate.now());
    }

    @Override
    public ProduitStockDto modifierProduit(long idProduit, ProduitRequest r) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        produitActif(idProduit);
        Produit p = valider(r, idProduit).avecId(idProduit);
        stock.majProduit(p);
        return calculer(p, stock.lots(idProduit), LocalDate.now());
    }

    @Override
    public void desactiver(long idProduit) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        Produit p = produitActif(idProduit);
        int reste = stock.lots(idProduit).stream().mapToInt(Lot::quantite).sum();
        if (reste > 0) {
            throw new ValidationException("Il reste " + reste + " " + p.unite() + " de « " + p.nom()
                    + " » : faites une sortie ou retirez les lots périmés avant de retirer le produit.");
        }
        stock.majProduit(new Produit(p.id(), p.nom(), p.categorie(), p.unite(), p.seuilAlerte(), p.fournisseur(), false));
    }

    @Override
    public ProduitDetailDto entree(EntreeStockRequest r) {
        UtilisateurDetailsDto u = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        Produit p = produitActif(r.idProduit());
        int quantite = quantite(r.quantite());
        String numero = Validation.texteFacultatif(r.numeroLot(), "Le numéro de lot", 40);
        LocalDate aujourdhui = LocalDate.now();
        if (r.datePeremption() == null && p.categorie().peremptionObligatoire()) {
            throw new ValidationException("La date de péremption est obligatoire pour un médicament.");
        }
        if (r.datePeremption() != null && !r.datePeremption().isAfter(aujourdhui)) {
            throw new ValidationException("Ce lot est périmé (" + r.datePeremption().format(DATE)
                    + ") : il ne peut pas entrer en stock.");
        }
        String motif = motif(r.motif(), "Livraison");
        LocalDateTime maintenant = maintenant();
        transactions.executer(() -> {
            Optional<Lot> existant = stock.lotIdentique(p.id(), numero, r.datePeremption());
            long idLot;
            if (existant.isPresent()) {
                idLot = existant.get().id();
                stock.majQuantite(idLot, existant.get().quantite() + quantite);
            } else {
                idLot = stock.saveLot(new Lot(null, p.id(), numero, r.datePeremption(), quantite, aujourdhui));
            }
            stock.saveMouvement(new Mouvement(null, p.id(), idLot, TypeMouvement.ENTREE, quantite, maintenant, motif,
                    u.id(), u.nomComplet(), numero));
            return null;
        });
        return detailDe(p);
    }

    @Override
    public ProduitDetailDto sortie(SortieStockRequest r) {
        UtilisateurDetailsDto u = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        Produit p = produitActif(r.idProduit());
        int quantite = quantite(r.quantite());
        String motif = motif(r.motif(), "Utilisation au cabinet");
        LocalDate aujourdhui = LocalDate.now();
        List<Lot> lots = stock.lots(p.id());
        List<Lot> utilisables = lots.stream().filter(l -> !l.perime(aujourdhui)).toList();
        int disponible = utilisables.stream().mapToInt(Lot::quantite).sum();
        if (quantite > disponible) {
            boolean perimes = lots.size() > utilisables.size();
            throw new ValidationException("Stock utilisable insuffisant : " + disponible + " " + p.unite()
                    + " disponible(s)" + (perimes ? " (les lots périmés ne peuvent pas être utilisés)." : "."));
        }
        LocalDateTime maintenant = maintenant();
        transactions.executer(() -> {
            int reste = quantite;
            for (Lot l : utilisables) {                    // déjà triés : péremption la plus proche d'abord
                int pris = Math.min(reste, l.quantite());
                stock.majQuantite(l.id(), l.quantite() - pris);
                stock.saveMouvement(new Mouvement(null, p.id(), l.id(), TypeMouvement.SORTIE, pris, maintenant, motif,
                        u.id(), u.nomComplet(), l.numero()));
                reste -= pris;
                if (reste == 0) {
                    break;
                }
            }
            return null;
        });
        return detailDe(p);
    }

    @Override
    public ProduitDetailDto retirerPerimes(long idProduit) {
        UtilisateurDetailsDto u = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        Produit p = produitActif(idProduit);
        LocalDate aujourdhui = LocalDate.now();
        List<Lot> perimes = stock.lots(idProduit).stream().filter(l -> l.perime(aujourdhui)).toList();
        if (perimes.isEmpty()) {
            throw new ValidationException("Aucun lot périmé pour « " + p.nom() + " ».");
        }
        LocalDateTime maintenant = maintenant();
        transactions.executer(() -> {
            for (Lot l : perimes) {
                stock.majQuantite(l.id(), 0);
                stock.saveMouvement(new Mouvement(null, idProduit, l.id(), TypeMouvement.PERIME, l.quantite(), maintenant,
                        "Lot périmé le " + l.peremption().format(DATE), u.id(), u.nomComplet(), l.numero()));
            }
            return null;
        });
        return detailDe(p);
    }

    // ----- Calculs

    /** Stock utilisable, stock périmé, prochaine péremption et alerte, à partir des lots. */
    static ProduitStockDto calculer(Produit p, List<Lot> lots, LocalDate aujourdhui) {
        int utilisable = 0;
        int perime = 0;
        LocalDate prochaine = null;
        for (Lot l : lots) {
            if (l.perime(aujourdhui)) {
                perime += l.quantite();
            } else {
                utilisable += l.quantite();
                if (l.peremption() != null && (prochaine == null || l.peremption().isBefore(prochaine))) {
                    prochaine = l.peremption();
                }
            }
        }
        EtatStock etat;
        if (utilisable == 0 && perime == 0) {
            etat = EtatStock.RUPTURE;
        } else if (perime > 0) {
            etat = EtatStock.PERIME;
        } else if (utilisable <= p.seuilAlerte()) {
            etat = EtatStock.A_COMMANDER;
        } else if (prochaine != null && !prochaine.isAfter(aujourdhui.plusDays(JOURS_ALERTE))) {
            etat = EtatStock.PEREMPTION_PROCHE;
        } else {
            etat = EtatStock.OK;
        }
        return new ProduitStockDto(p.id(), p.nom(), p.categorie(), p.unite(), p.seuilAlerte(), p.fournisseur(),
                utilisable, perime, prochaine, etat);
    }

    private ProduitDetailDto detailDe(Produit p) {
        LocalDate aujourdhui = LocalDate.now();
        List<Lot> lots = stock.lots(p.id());
        List<LotDto> lotsDto = lots.stream().map(l -> new LotDto(l.id(), l.numero(), l.peremption(), l.quantite(),
                l.dateEntree(), l.peremption() == null ? null : ChronoUnit.DAYS.between(aujourdhui, l.peremption())))
                .toList();
        List<MouvementDto> mouvements = stock.mouvements(p.id(), MOUVEMENTS_AFFICHES).stream()
                .map(m -> new MouvementDto(m.date(), m.type(), m.quantite(), m.numeroLot(), m.motif(), m.nomUtilisateur()))
                .toList();
        return new ProduitDetailDto(calculer(p, lots, aujourdhui), lotsDto, mouvements);
    }

    private Produit valider(ProduitRequest r, Long idProduit) {
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        String nom = Validation.texteObligatoire(r.nom(), "Le nom du produit", 120);
        if (r.categorie() == null) {
            throw new ValidationException("Choisissez la catégorie du produit.");
        }
        String unite = Validation.texteObligatoire(r.unite(), "L'unité (boîte, flacon, carpule…)", 30);
        if (r.seuilAlerte() < 0 || r.seuilAlerte() > QUANTITE_MAX) {
            throw new ValidationException("Le seuil d'alerte doit être compris entre 0 et " + QUANTITE_MAX + ".");
        }
        String fournisseur = Validation.texteFacultatif(r.fournisseur(), "Le fournisseur", 120);
        if (stock.nomExiste(nom, idProduit)) {
            throw new ValidationException("Un produit nommé « " + nom + " » existe déjà.");
        }
        return new Produit(null, nom, r.categorie(), unite, r.seuilAlerte(), fournisseur, true);
    }

    private Produit produit(long idProduit) {
        return stock.findProduit(idProduit).orElseThrow(() -> new ValidationException("Produit introuvable."));
    }

    private Produit produitActif(long idProduit) {
        Produit p = produit(idProduit);
        if (!p.actif()) {
            throw new ValidationException("« " + p.nom() + " » a été retiré de la liste des produits.");
        }
        return p;
    }

    private static int quantite(int q) {
        if (q < 1 || q > QUANTITE_MAX) {
            throw new ValidationException("La quantité doit être comprise entre 1 et " + QUANTITE_MAX + ".");
        }
        return q;
    }

    private static String motif(String saisi, String parDefaut) {
        String m = Validation.texteFacultatif(saisi, "Le motif", 255);
        return Objects.requireNonNullElse(m, parDefaut);
    }

    private static long compter(List<ProduitStockDto> produits, EtatStock etat) {
        return produits.stream().filter(p -> p.etat() == etat).count();
    }

    private static LocalDateTime maintenant() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
