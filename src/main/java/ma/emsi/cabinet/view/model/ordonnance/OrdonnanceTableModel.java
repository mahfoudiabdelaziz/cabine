package ma.emsi.cabinet.view.model.ordonnance;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;

/** Liste des ordonnances affichée dans l'écran Ordonnances. */
public class OrdonnanceTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] COLONNES = {"N°", "Date", "Patient", "Consultation", "Médicaments"};

    private final List<OrdonnanceDetailsDto> lignes = new ArrayList<>();

    public void remplacer(List<OrdonnanceDetailsDto> nouvellesLignes) {
        lignes.clear();
        lignes.addAll(nouvellesLignes);
        fireTableDataChanged();
    }

    public OrdonnanceDetailsDto getLigne(int index) {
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
        return switch (colonne) {
            case 3, 4 -> Long.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        OrdonnanceDetailsDto o = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> o.numero();
            case 1 -> o.dateEmission().format(DATE);
            case 2 -> o.nomPatient();
            case 3 -> o.idConsultation();
            case 4 -> (long) o.lignes().size();
            default -> null;
        };
    }
}
