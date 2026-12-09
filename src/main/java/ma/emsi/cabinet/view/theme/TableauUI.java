package ma.emsi.cabinet.view.theme;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.LookAndFeel;
import javax.swing.SwingConstants;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicTableUI;
import javax.swing.table.JTableHeader;

/**
 * Tableaux : lignes hautes, traits horizontaux seulement, en-têtes alignés à gauche,
 * et la ligne sous la souris légèrement teintée.
 */
public class TableauUI extends BasicTableUI {

    private static final String LIGNE_SURVOLEE = "ds.ligneSurvolee";

    private final MouseAdapter survol = new MouseAdapter() {
        @Override
        public void mouseMoved(MouseEvent e) {
            changerSurvol(table.rowAtPoint(e.getPoint()));
        }

        @Override
        public void mouseExited(MouseEvent e) {
            changerSurvol(-1);
        }
    };

    public static ComponentUI createUI(JComponent c) {
        return new TableauUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        LookAndFeel.installProperty(table, "rowHeight", Charte.HAUTEUR_LIGNE_TABLEAU);   // sauf si l'écran l'a choisie
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        JTableHeader entete = table.getTableHeader();
        if (entete != null) {
            entete.setReorderingAllowed(false);
            if (entete.getDefaultRenderer() instanceof JLabel rendu && rendu instanceof UIResource) {
                rendu.setHorizontalAlignment(SwingConstants.LEADING);
            }
        }
    }

    @Override
    protected void installListeners() {
        super.installListeners();
        table.addMouseMotionListener(survol);
        table.addMouseListener(survol);
    }

    @Override
    protected void uninstallListeners() {
        table.removeMouseMotionListener(survol);
        table.removeMouseListener(survol);
        super.uninstallListeners();
    }

    private void changerSurvol(int ligne) {
        Object avant = table.getClientProperty(LIGNE_SURVOLEE);
        int ancienne = avant instanceof Integer i ? i : -1;
        if (ancienne == ligne) {
            return;
        }
        table.putClientProperty(LIGNE_SURVOLEE, ligne);
        repeindreLigne(ancienne);
        repeindreLigne(ligne);
    }

    private void repeindreLigne(int ligne) {
        if (ligne >= 0 && ligne < table.getRowCount()) {
            Rectangle r = table.getCellRect(ligne, 0, true);
            table.repaint(0, r.y, table.getWidth(), r.height);
        }
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        super.paint(g, c);
        Object valeur = table.getClientProperty(LIGNE_SURVOLEE);
        if (valeur instanceof Integer ligne && ligne >= 0 && ligne < table.getRowCount()
                && !table.isRowSelected(ligne) && table.isEnabled()) {
            Rectangle r = table.getCellRect(ligne, 0, true);
            g.setColor(Charte.alpha(Charte.PRIMAIRE, 14));
            g.fillRect(0, r.y, table.getWidth(), r.height);
        }
    }
}
