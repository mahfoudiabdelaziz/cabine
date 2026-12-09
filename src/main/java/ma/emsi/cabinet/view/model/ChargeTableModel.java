package ma.emsi.cabinet.view.model;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.ChargeDto;

/** Modèle UI de l'historique des charges (module d'Aya). */
public class ChargeTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Date", "Titre", "Description", "Montant (MAD)"};

    private final List<ChargeDto> lignes = new ArrayList<>();

    public void remplacer(List<ChargeDto> nouvellesLignes) {
        lignes.clear();
        lignes.addAll(nouvellesLignes);
        fireTableDataChanged();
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
    public Object getValueAt(int ligne, int colonne) {
        ChargeDto c = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> Formats.date(c.date());
            case 1 -> c.titre();
            case 2 -> c.description() == null ? "" : c.description();
            default -> Formats.montant(c.montant());
        };
    }
}
