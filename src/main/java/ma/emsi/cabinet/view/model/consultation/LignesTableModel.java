package ma.emsi.cabinet.view.model.consultation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

/**
 * Modèle de table générique en lecture seule : une ligne = un DTO, une colonne = une fonction de lecture.
 * Les trois tables du module (historique, interventions, catalogue) en sont des instances.
 */
public class LignesTableModel<T> extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final List<String> noms = new ArrayList<>();
    private final List<Class<?>> types = new ArrayList<>();
    private final transient List<Function<T, Object>> lecteurs = new ArrayList<>();
    private final transient List<T> lignes = new ArrayList<>();

    public LignesTableModel<T> colonne(String nom, Class<?> type, Function<T, Object> lecteur) {
        noms.add(nom);
        types.add(type);
        lecteurs.add(lecteur);
        return this;
    }

    public void remplacer(List<T> nouvellesLignes) {
        lignes.clear();
        lignes.addAll(nouvellesLignes);
        fireTableDataChanged();
    }

    public void ajouter(T ligne) {
        lignes.add(ligne);
        fireTableRowsInserted(lignes.size() - 1, lignes.size() - 1);
    }

    public void retirer(int index) {
        lignes.remove(index);
        fireTableRowsDeleted(index, index);
    }

    public T getLigne(int index) {
        return lignes.get(index);
    }

    public List<T> getLignes() {
        return List.copyOf(lignes);
    }

    @Override
    public int getRowCount() {
        return lignes.size();
    }

    @Override
    public int getColumnCount() {
        return noms.size();
    }

    @Override
    public String getColumnName(int colonne) {
        return noms.get(colonne);
    }

    @Override
    public Class<?> getColumnClass(int colonne) {
        return types.get(colonne);
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        return lecteurs.get(colonne).apply(lignes.get(ligne));
    }
}
