package ma.emsi.cabinet.view.model.facturation;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto;
import ma.emsi.cabinet.view.facturation.Montants;

/** Situation financière par patient, consultations clôturées à facturer comprises. */
public class SituationTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    public static final int COLONNE_ETAT = 6;
    private static final String[] COLONNES =
            {"Patient", "Factures", "À facturer", "Total facturé", "Total payé", "Reste à payer", "État"};

    private final List<SituationFinanciereDto> lignes = new ArrayList<>();

    public void remplacer(List<SituationFinanciereDto> nouvelles) {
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
    public Class<?> getColumnClass(int colonne) {
        return colonne == 1 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        SituationFinanciereDto s = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> s.nomPatient();
            case 1 -> s.nombreFactures();
            case 2 -> Montants.formater(s.aFacturer());
            case 3 -> Montants.formater(s.totalFacture());
            case 4 -> Montants.formater(s.totalPaye());
            case 5 -> Montants.formater(s.resteAPayer());
            case COLONNE_ETAT -> etat(s);
            default -> null;
        };
    }

    private static String etat(SituationFinanciereDto s) {
        if (s.aFacturer().signum() > 0) {
            return "À facturer";
        }
        return s.resteDu().signum() > 0 ? "Reste à payer" : "À jour";
    }
}
