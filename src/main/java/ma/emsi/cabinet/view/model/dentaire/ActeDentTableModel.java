package ma.emsi.cabinet.view.model.dentaire;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;

/** Historique des actes réalisés sur une dent (lecture seule). */
public class ActeDentTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Date", "Acte", "Médecin"};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<ActeDentDto> lignes = new ArrayList<>();

    public void remplacer(List<ActeDentDto> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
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
        ActeDentDto a = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> a.date().format(DATE);
            case 1 -> a.quantite() > 1 ? a.libelle() + " ×" + a.quantite() : a.libelle();
            default -> a.medecin();
        };
    }
}
