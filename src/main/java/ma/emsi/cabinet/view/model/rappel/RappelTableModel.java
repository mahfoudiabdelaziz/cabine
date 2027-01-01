package ma.emsi.cabinet.view.model.rappel;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;
import ma.emsi.cabinet.model.entity.rappel.Canal;

/**
 * Rendez-vous à rappeler : la case « à envoyer » et le canal sont modifiables ligne par ligne.
 * Un patient sans portable valide ne peut pas être coché ; un patient déjà rappelé est décoché par défaut.
 */
public class RappelTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    public static final int COL_COCHE = 0;
    public static final int COL_CANAL = 6;
    private static final String[] COLONNES = {"", "Heure", "Patient", "Téléphone", "Médecin", "Motif", "Canal",
        "Dernier rappel"};
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    /** Ligne affichée : le rendez-vous et les choix de la secrétaire. */
    public static final class Ligne {
        private final RendezVousRappelDto rdv;
        private boolean cochee;
        private Canal canal;

        Ligne(RendezVousRappelDto rdv, Canal canal) {
            this.rdv = rdv;
            this.canal = canal;
            this.cochee = rdv.portableValide() && !rdv.dejaRappele();
        }

        public RendezVousRappelDto rdv() {
            return rdv;
        }

        public Canal canal() {
            return canal;
        }
    }

    private final List<Ligne> lignes = new ArrayList<>();

    public void remplacer(List<RendezVousRappelDto> rdvs, Canal canalParDefaut) {
        lignes.clear();
        for (RendezVousRappelDto r : rdvs) {
            lignes.add(new Ligne(r, canalParDefaut));
        }
        fireTableDataChanged();
    }

    /** Applique le même canal à toutes les lignes. */
    public void appliquerCanal(Canal canal) {
        lignes.forEach(l -> l.canal = canal);
        fireTableDataChanged();
    }

    public List<Ligne> cochees() {
        return lignes.stream().filter(l -> l.cochee).toList();
    }

    public Ligne getLigne(int ligne) {
        return lignes.get(ligne);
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
            case COL_COCHE -> Boolean.class;
            case COL_CANAL -> Canal.class;
            default -> String.class;
        };
    }

    @Override
    public boolean isCellEditable(int ligne, int colonne) {
        return (colonne == COL_COCHE || colonne == COL_CANAL) && lignes.get(ligne).rdv.portableValide();
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        Ligne l = lignes.get(ligne);
        RendezVousRappelDto r = l.rdv;
        return switch (colonne) {
            case COL_COCHE -> l.cochee;
            case 1 -> r.debut().format(HEURE);
            case 2 -> r.patient();
            case 3 -> r.portableValide() ? r.telephone() : r.telephone() + " (pas un portable)";
            case 4 -> r.medecin();
            case 5 -> r.motif() == null ? "" : r.motif();
            case COL_CANAL -> l.canal;
            default -> r.dernierRappel() == null ? "Jamais rappelé" : r.dernierRappel();
        };
    }

    @Override
    public void setValueAt(Object valeur, int ligne, int colonne) {
        Ligne l = lignes.get(ligne);
        if (colonne == COL_COCHE && valeur instanceof Boolean b) {
            l.cochee = b;
        } else if (colonne == COL_CANAL && valeur instanceof Canal c) {
            l.canal = c;
        }
        fireTableCellUpdated(ligne, colonne);
    }
}
