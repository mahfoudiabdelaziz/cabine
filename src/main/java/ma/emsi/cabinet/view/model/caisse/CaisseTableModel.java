package ma.emsi.cabinet.view.model.caisse;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.caisse.JournalCaisseDto;
import ma.emsi.cabinet.view.facturation.Montants;

/** Encaissements d'une journée. */
public class CaisseTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Heure", "Patient", "Facture", "Mode de paiement", "Montant"};
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final List<JournalCaisseDto.Ligne> lignes = new ArrayList<>();

    public void remplacer(List<JournalCaisseDto.Ligne> nouvelles) {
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
        JournalCaisseDto.Ligne l = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> l.heure().format(HEURE);
            case 1 -> l.nomPatient();
            case 2 -> l.numeroFacture();
            case 3 -> l.mode().getLibelle();
            case 4 -> Montants.formater(l.montant());
            default -> null;
        };
    }
}
