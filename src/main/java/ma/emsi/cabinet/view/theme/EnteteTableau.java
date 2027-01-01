package ma.emsi.cabinet.view.theme;

import java.awt.Component;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.UIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import ma.emsi.cabinet.view.langue.TraductionAutomatique;

/** Titre de colonne aligné comme les valeurs de la colonne, avec un chevron sur la colonne triée. */
final class EnteteTableau extends DefaultTableCellRenderer implements UIResource {

    private static final long serialVersionUID = 1L;
    private final transient Icon croissant = new Chevron(SwingConstants.NORTH, 12, Charte.PRIMAIRE);
    private final transient Icon decroissant = new Chevron(SwingConstants.SOUTH, 12, Charte.PRIMAIRE);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection, boolean focus,
                                                   int ligne, int colonne) {
        super.getTableCellRendererComponent(table, valeur, false, false, ligne, colonne);
        JTableHeader entete = table == null ? null : table.getTableHeader();
        if (entete != null) {
            setFont(entete.getFont());
            setForeground(entete.getForeground());
            setBackground(entete.getBackground());
            setHorizontalAlignment(alignement(table, colonne));
            setIcon(tri(table, table.convertColumnIndexToModel(colonne)));
            setHorizontalTextPosition(LEADING);
        }
        setBorder(UIManager.getBorder("TableHeader.cellBorder"));
        return this;
    }

    private static int alignement(JTable table, int colonne) {
        TableCellRenderer rendu = TraductionAutomatique.origine(table.getCellRenderer(0, colonne));
        if (rendu instanceof AbstractButton) {
            return CENTER;                                              // colonne à cocher
        }
        int valeurs = rendu instanceof JLabel l ? l.getHorizontalAlignment() : LEADING;
        return valeurs == RIGHT || valeurs == TRAILING || valeurs == CENTER ? valeurs : LEADING;
    }

    private Icon tri(JTable table, int colonneModele) {
        RowSorter<?> trieur = table.getRowSorter();
        List<? extends RowSorter.SortKey> cles = trieur == null ? List.of() : trieur.getSortKeys();
        if (cles.isEmpty() || cles.get(0).getColumn() != colonneModele || cles.get(0).getSortOrder() == SortOrder.UNSORTED) {
            return null;
        }
        return cles.get(0).getSortOrder() == SortOrder.ASCENDING ? croissant : decroissant;
    }
}
