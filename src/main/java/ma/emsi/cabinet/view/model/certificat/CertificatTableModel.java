package ma.emsi.cabinet.view.model.certificat;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.certificat.CertificatDto;

/** Lignes du tableau de l'écran « Certificats ». */
public class CertificatTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter COURT = DateTimeFormatter.ofPattern("dd/MM");
    private static final String[] COLONNES = {"N°", "Date", "Patient", "Type", "Période", "Statut"};

    private final transient List<CertificatDto> lignes = new ArrayList<>();

    public void remplacer(List<CertificatDto> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
        fireTableDataChanged();
    }

    public CertificatDto getLigne(int index) {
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
        CertificatDto c = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> c.numero();
            case 1 -> c.dateEmission().format(DATE);
            case 2 -> c.nomPatient();
            case 3 -> c.typeLibelle();
            case 4 -> c.nombreJours() == null ? "—"
                    : c.nombreJours() + " j · " + c.dateDebut().format(COURT) + " → " + c.dateFin().format(COURT);
            default -> c.annule() ? "Annulé" : "Valide";
        };
    }
}
