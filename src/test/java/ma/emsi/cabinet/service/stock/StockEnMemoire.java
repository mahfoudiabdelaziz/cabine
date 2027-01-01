package ma.emsi.cabinet.service.stock;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.stock.Lot;
import ma.emsi.cabinet.model.entity.stock.Mouvement;
import ma.emsi.cabinet.model.entity.stock.Produit;
import ma.emsi.cabinet.repository.api.stock.StockRepository;

/** Fausse base du stock pour les tests (même ordre de lots que la vraie : péremption la plus proche d'abord). */
class StockEnMemoire implements StockRepository {

    final Map<Long, Produit> produits = new LinkedHashMap<>();
    final Map<Long, Lot> lots = new LinkedHashMap<>();
    final List<Mouvement> mouvements = new ArrayList<>();

    private static final Comparator<Lot> ORDRE = Comparator
            .comparing((Lot l) -> l.peremption() == null)
            .thenComparing(Lot::peremption, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Lot::id);

    @Override
    public List<Produit> produitsActifs() {
        return produits.values().stream().filter(Produit::actif).toList();
    }

    @Override
    public Optional<Produit> findProduit(long idProduit) {
        return Optional.ofNullable(produits.get(idProduit));
    }

    @Override
    public boolean nomExiste(String nom, Long saufIdProduit) {
        return produits.values().stream()
                .anyMatch(p -> p.nom().equalsIgnoreCase(nom) && !Objects.equals(p.id(), saufIdProduit));
    }

    @Override
    public long saveProduit(Produit p) {
        long id = produits.size() + 1L;
        produits.put(id, p.avecId(id));
        return id;
    }

    @Override
    public void majProduit(Produit p) {
        produits.put(p.id(), p);
    }

    @Override
    public List<Lot> lotsEnStock() {
        return lots.values().stream().filter(l -> l.quantite() > 0).sorted(ORDRE).toList();
    }

    @Override
    public List<Lot> lots(long idProduit) {
        return lotsEnStock().stream().filter(l -> l.idProduit() == idProduit).toList();
    }

    @Override
    public Optional<Lot> lotIdentique(long idProduit, String numero, LocalDate peremption) {
        return lots.values().stream().filter(l -> l.idProduit() == idProduit && Objects.equals(l.numero(), numero)
                && Objects.equals(l.peremption(), peremption)).findFirst();
    }

    @Override
    public long saveLot(Lot l) {
        long id = lots.size() + 1L;
        lots.put(id, l.avecId(id));
        return id;
    }

    @Override
    public void majQuantite(long idLot, int quantite) {
        lots.put(idLot, lots.get(idLot).avecQuantite(quantite));
    }

    @Override
    public long saveMouvement(Mouvement m) {
        mouvements.add(m);
        return mouvements.size();
    }

    @Override
    public List<Mouvement> mouvements(long idProduit, int limite) {
        List<Mouvement> l = new ArrayList<>(mouvements.stream().filter(m -> m.idProduit() == idProduit).toList());
        java.util.Collections.reverse(l);
        return l.stream().limit(limite).toList();
    }

    /** Ajoute directement un lot (même périmé) pour préparer un test. */
    long lot(long idProduit, String numero, LocalDate peremption, int quantite) {
        return saveLot(new Lot(null, idProduit, numero, peremption, quantite, LocalDate.now().minusDays(30)));
    }
}
