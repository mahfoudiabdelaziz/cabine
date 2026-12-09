package ma.emsi.cabinet.view.model;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.RendezVousLigneDto;

/** Modèle UI des listes « rendez-vous de la période » et « file d'attente » du tableau de bord. */
public class RendezVousTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Date", "Heure", "Patient", "Statut"};

    private final List<RendezVousLigneDto> lignes = new ArrayList<>();

    public void remplacer(List<RendezVousLigneDto> nouvellesLignes) {
        lignes.clear();
        lignes.addAll(nouvellesLignes);
        fireTableDataChanged();
    }

    public RendezVousLigneDto getLigne(int index) {
        return lignes.get(index);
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
        RendezVousLigneDto r = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> Formats.date(r.heure().toLocalDate());
            case 1 -> Formats.heure(r.heure().toLocalTime());
            case 2 -> r.patient();
            default -> r.statut();
        };
    }
}
