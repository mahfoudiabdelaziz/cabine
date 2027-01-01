package ma.emsi.cabinet.view.model.patient;

import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.view.model.Formats;

/** Même modèle en lecture seule dans les deux onglets du dossier. */
public final class RendezVousPatientTableModel extends AbstractTableModel {
    private static final String[] COLONNES = {"Date", "Heure", "Médecin", "Motif", "Statut"};
    private List<RendezVousPatientDto> lignes = List.of();

    public void remplacer(List<RendezVousPatientDto> resultat) {
        lignes = List.copyOf(resultat);
        fireTableDataChanged();
    }

    @Override public int getRowCount() { return lignes.size(); }
    @Override public int getColumnCount() { return COLONNES.length; }
    @Override public String getColumnName(int colonne) { return COLONNES[colonne]; }

    @Override public Object getValueAt(int ligne, int colonne) {
        var rdv = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> Formats.date(rdv.debut().toLocalDate());
            case 1 -> Formats.heure(rdv.debut().toLocalTime()) + " – "
                    + (rdv.fin().toLocalDate().equals(rdv.debut().toLocalDate())
                       ? "" : Formats.date(rdv.fin().toLocalDate()) + " ")
                    + Formats.heure(rdv.fin().toLocalTime());
            case 2 -> rdv.medecin();
            case 3 -> rdv.motif() == null || rdv.motif().isBlank() ? "—" : rdv.motif();
            case 4 -> rdv.statut();
            default -> throw new IndexOutOfBoundsException(colonne);
        };
    }
}
