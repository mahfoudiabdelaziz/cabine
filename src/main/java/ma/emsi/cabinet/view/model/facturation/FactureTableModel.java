package ma.emsi.cabinet.view.model.facturation;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.view.facturation.Montants;

/** Liste des factures de l'écran Facturation. */
public class FactureTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] COLONNES = {"N°", "Date", "Patient", "Consultation", "Total", "Payé", "Reste dû", "Statut"};

    private final List<FactureDetailsDto> lignes = new ArrayList<>();

    public void remplacer(List<FactureDetailsDto> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
        fireTableDataChanged();
    }

    public FactureDetailsDto getLigne(int index) {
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
    public Class<?> getColumnClass(int colonne) {
        return colonne == 3 ? Long.class : String.class;
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        FactureDetailsDto f = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> f.numero();
            case 1 -> f.dateFacture().format(DATE);
            case 2 -> f.nomPatient();
            case 3 -> f.idConsultation();
            case 4 -> Montants.formater(f.montantTotal());
            case 5 -> Montants.formater(f.montantPaye());
            case 6 -> Montants.formater(f.resteDu());
            case 7 -> f.statut();
            default -> null;
        };
    }
}
