package ma.emsi.cabinet.view.agenda;

import static ma.emsi.cabinet.view.theme.Charte.*;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import ma.emsi.cabinet.dto.response.SalleAttenteDto.Etat;
import ma.emsi.cabinet.view.model.agenda.SalleAttenteTableModel;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.view.theme.Pictos;

/** Tableau de lecture seule : le tri manuel ne doit pas suggérer un autre ordre de passage. */
final class TableSalle extends JTable {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final SalleAttenteTableModel donnees;
    private Etat etat = Etat.ATTENTE;

    TableSalle(SalleAttenteTableModel donnees) {
        super(donnees);
        this.donnees = donnees;
        setRowHeight(56);
        setFillsViewportHeight(true);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(BORDURE);
        setBackground(SURFACE);
        setRowSelectionAllowed(false);
        setAutoCreateRowSorter(false);
        setDefaultRenderer(Object.class, new Cellule());
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setPreferredSize(new Dimension(0, 38));
        DefaultTableCellRenderer titre = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object valeur,
                    boolean selection, boolean focus, int ligne, int col) {
                super.getTableCellRendererComponent(table, valeur, false, false, ligne, col);
                setForeground(TEXTE_MOYEN);
                setBackground(FOND);
                setFont(gras(13));
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
                setHorizontalAlignment(col == 0 || col == 5 ? CENTER : LEFT);
                return this;
            }
        };
        getTableHeader().setDefaultRenderer(titre);
        int[] tailles = {64, 226, 192, 144, 115, 110};
        for (int i = 0; i < tailles.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(tailles[i]);
        }
        getColumnModel().getColumn(0).setMaxWidth(86);
        getColumnModel().getColumn(3).setMinWidth(144);
        getColumnModel().getColumn(4).setMinWidth(110);
        getColumnModel().getColumn(5).setMinWidth(100);
    }

    void afficherEtat(Etat nouvelEtat) {
        etat = nouvelEtat;
        for (int i = 0; i < getColumnCount(); i++) {
            getColumnModel().getColumn(i).setHeaderValue(donnees.getColumnName(i));
        }
        getTableHeader().repaint();
    }

    @Override public String getToolTipText(MouseEvent e) {
        int ligne = rowAtPoint(e.getPoint());
        if (ligne < 0) return null;
        var p = donnees.passage(ligne);
        return "RDV n° " + p.idRdv() + "  •  " + p.patient() + "  •  " + p.medecin()
                + "  •  Créneau du " + p.debut().format(FORMAT);
    }

    private final class Cellule extends DefaultTableCellRenderer {
        Cellule() {
            putClientProperty("html.disable", true);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object valeur,
                boolean selection, boolean focus, int ligne, int col) {
            super.getTableCellRendererComponent(table, valeur, false, false, ligne, col);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
            setIcon(col == 1 ? Pictos.avatar(valeur.toString(), 30) : null);
            setIconTextGap(10);
            setFont(police(col <= 1 ? Font.BOLD : Font.PLAIN, col == 4 ? 13 : 14));
            setHorizontalAlignment(col == 0 || col == 5 ? CENTER : LEFT);
            setForeground(col == 0 && etat == Etat.ATTENTE ? PRIMAIRE : col == 1 ? TEXTE : TEXTE_MOYEN);
            setBackground(SURFACE);
            if (col == 5 && etat == Etat.ATTENTE) {
                long minutes = donnees.minutes(ligne);
                return pastille(valeur.toString(), minutes >= 30 ? ROUGE : minutes >= 15 ? ORANGE : VERT,
                        minutes >= 30 ? ROUGE_DOUX : minutes >= 15 ? ORANGE_DOUX : VERT_DOUX);
            }
            if (col == 5 && etat == Etat.EN_COURS) return pastille("En cours", BLEU, BLEU_DOUX);
            if (col == 5 && etat == Etat.A_VERIFIER) return pastille("À vérifier", ORANGE, ORANGE_DOUX);
            return this;
        }

        private Component pastille(String valeur, Color texte, Color fond) {
            JPanel cadre = new JPanel(new java.awt.GridBagLayout());
            cadre.setBackground(SURFACE);
            cadre.add(new Pastille(valeur, texte, fond));
            return cadre;
        }
    }
}
