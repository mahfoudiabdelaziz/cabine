package ma.emsi.cabinet.view.model.agenda;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Passage;

public final class SalleAttenteTableModel extends AbstractTableModel {
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] COLONNES = {"Rang", "Patient", "Médecin", "Arrivée", "Passage", "Attente"};
    private List<Passage> lignes = List.of();
    private int[] rangs = {};
    private LocalDateTime maintenant;
    private Etat etat = Etat.ATTENTE;

    public void remplacer(Etat etat, List<Passage> lignes, LocalDateTime maintenant) {
        this.etat = etat;
        this.lignes = List.copyOf(lignes);
        this.maintenant = maintenant;
        rangs = new int[lignes.size()];
        var compteurs = new HashMap<Long, Integer>();
        for (int i = 0; i < lignes.size(); i++) {
            rangs[i] = compteurs.merge(lignes.get(i).idMedecin(), 1, Integer::sum);
        }
        fireTableDataChanged();
    }

    public void actualiserHeure(LocalDateTime heure) {
        maintenant = heure;
        if (etat == Etat.ATTENTE && !lignes.isEmpty()) fireTableRowsUpdated(0, lignes.size() - 1);
    }

    public Passage passage(int ligne) { return lignes.get(ligne); }
    public long minutes(int ligne) { return passage(ligne).minutesAttente(maintenant); }
    @Override public int getRowCount() { return lignes.size(); }
    @Override public int getColumnCount() { return COLONNES.length; }
    @Override public String getColumnName(int i) {
        if (i == 0 && etat != Etat.ATTENTE) return "RDV";
        if (i == 5 && etat != Etat.ATTENTE) return etat == Etat.TERMINE ? "Clôture" : "État";
        return COLONNES[i];
    }

    @Override public String getValueAt(int ligne, int col) {
        Passage p = passage(ligne);
        return switch (col) {
            case 0 -> etat == Etat.ATTENTE ? String.valueOf(rangs[ligne]) : "#" + p.idRdv();
            case 1 -> p.patient();
            case 2 -> p.medecin();
            case 3 -> p.arrivee() == null ? "Inconnue" : p.arrivee().format(
                    p.arrivee().toLocalDate().equals(maintenant.toLocalDate()) ? HEURE : DATE);
            case 4 -> p.typePassage();
            case 5 -> switch (etat) {
                case ATTENTE -> duree(minutes(ligne));
                case EN_COURS -> "En cours";
                case TERMINE -> p.cloture() == null ? "—" : p.cloture().format(HEURE);
                case A_VERIFIER -> "À vérifier";
            };
            default -> throw new IndexOutOfBoundsException(col);
        };
    }

    public static String duree(long minutes) {
        if (minutes == 0) return "< 1 min";
        return minutes < 60 ? minutes + " min" : "%d h %02d".formatted(minutes / 60, minutes % 60);
    }
}
