package ma.emsi.cabinet.view.model.ordonnance;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.emsi.cabinet.dto.request.ordonnance.LigneOrdonnanceRequest;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;

/** Médicaments en cours de saisie dans le formulaire d'ordonnance. */
public class LigneOrdonnanceTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Médicament", "Posologie", "Durée (jours)", "Quantité"};

    /** Ligne saisie : le médicament choisi (pour l'affichage) et ses paramètres. */
    public record LigneSaisie(MedicamentDto medicament, String posologie, int dureeJours, int quantite) {
    }

    private final List<LigneSaisie> lignes = new ArrayList<>();

    public void ajouter(LigneSaisie ligne) {
        lignes.add(ligne);
        fireTableRowsInserted(lignes.size() - 1, lignes.size() - 1);
    }

    public void retirer(int index) {
        lignes.remove(index);
        fireTableRowsDeleted(index, index);
    }

    /** Les lignes au format attendu par le contrôleur. */
    public List<LigneOrdonnanceRequest> versRequetes() {
        return lignes.stream()
                .map(l -> new LigneOrdonnanceRequest(l.medicament().id(), l.posologie(), l.dureeJours(), l.quantite()))
                .toList();
    }

    @Override
    public int getRowCount() {
        return lignes.size();
    }

    @Override
    public int getColumnCount() {
        return COLONNES.length;
    }

    @Override
    public String getColumnName(int colonne) {
        return COLONNES[colonne];
    }

    @Override
    public Class<?> getColumnClass(int colonne) {
        return colonne >= 2 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        LigneSaisie l = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> l.medicament().libelle();
            case 1 -> l.posologie();
            case 2 -> l.dureeJours();
            case 3 -> l.quantite();
            default -> null;
        };
    }
}
