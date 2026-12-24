package ma.emsi.cabinet.view.model.stock;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.stock.LotDto;
import ma.emsi.cabinet.dto.response.stock.MouvementDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;

/** Modèles des trois tableaux de l'écran Stock : produits, lots du produit choisi, derniers mouvements. */
public final class StockTableModels {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private StockTableModels() {
    }

    /** Tableau en lecture seule, colonnes décrites par des fonctions. */
    public static class Tableau<T> extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] colonnes;
        private final transient List<Function<T, Object>> valeurs;
        private final transient List<T> lignes = new ArrayList<>();

        Tableau(String[] colonnes, List<Function<T, Object>> valeurs) {
            this.colonnes = colonnes;
            this.valeurs = valeurs;
        }

        public void remplacer(List<T> nouvelles) {
            lignes.clear();
            lignes.addAll(nouvelles);
            fireTableDataChanged();
        }

        public T getLigne(int ligne) {
            return lignes.get(ligne);
        }

        @Override
        public int getRowCount() {
            return lignes.size();
        }

        @Override
        public int getColumnCount() {
            return colonnes.length;
        }

        @Override
        public String getColumnName(int colonne) {
            return colonnes[colonne];
        }

        @Override
        public Object getValueAt(int ligne, int colonne) {
            return valeurs.get(colonne).apply(lignes.get(ligne));
        }
    }

    public static Tableau<ProduitStockDto> produits() {
        return new Tableau<>(new String[] {"Produit", "Catégorie", "Stock utilisable", "Seuil", "Péremption",
            "État"}, List.of(
                ProduitStockDto::nom,
                p -> p.categorie().libelle(),
                p -> p.stockUtilisable() + " " + p.unite() + (p.stockPerime() > 0 ? "  (+" + p.stockPerime() + " périmé)" : ""),
                ProduitStockDto::seuilAlerte,
                p -> p.prochainePeremption() == null ? "—" : p.prochainePeremption().format(DATE),
                p -> p.etat().libelle()));
    }

    public static Tableau<LotDto> lots() {
        return new Tableau<>(new String[] {"Lot", "Péremption", "Qté"}, List.of(
                l -> l.numero() == null ? "—" : l.numero(),
                l -> l.peremption() == null ? "Ne périme pas" : l.peremption().format(DATE)
                        + (l.perime() ? " (périmé)" : l.joursRestants() <= 30 ? " (" + l.joursRestants() + " j)" : ""),
                LotDto::quantite));
    }

    public static Tableau<MouvementDto> mouvements() {
        return new Tableau<>(new String[] {"Date", "Mouvement", "Qté", "Par"}, List.of(
                m -> m.date().format(DATE_HEURE),
                m -> m.type().libelle() + (m.numeroLot() == null ? "" : " · " + m.numeroLot()),
                m -> (m.type().name().equals("ENTREE") ? "+" : "−") + m.quantite(),
                MouvementDto::utilisateur));
    }
}
