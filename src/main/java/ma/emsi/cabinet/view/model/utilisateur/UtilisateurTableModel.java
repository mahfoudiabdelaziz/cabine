package ma.emsi.cabinet.view.model.utilisateur;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;

/** Modèle UI de la table des utilisateurs : affiche des DTO, jamais des entités. */
public class UtilisateurTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLONNES = {"Id", "Login", "Nom complet", "Rôle", "Actif"};

    private final List<UtilisateurDetailsDto> lignes = new ArrayList<>();

    public void remplacer(List<UtilisateurDetailsDto> nouvellesLignes) {
        lignes.clear();
        lignes.addAll(nouvellesLignes);
        fireTableDataChanged();
    }

    public UtilisateurDetailsDto getLigne(int index) {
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
            case 0 -> Long.class;
            case 4 -> Boolean.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int ligne, int colonne) {
        UtilisateurDetailsDto u = lignes.get(ligne);
        return switch (colonne) {
            case 0 -> u.id();
            case 1 -> u.login();
            case 2 -> u.nomComplet();
            case 3 -> u.role().libelle();
            default -> u.actif();
        };
    }
}
