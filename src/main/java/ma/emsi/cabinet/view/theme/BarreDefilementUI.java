package ma.emsi.cabinet.view.theme;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Barres de défilement fines et arrondies, sans flèches. */
public class BarreDefilementUI extends BasicScrollBarUI {

    private static final int EPAISSEUR = 10;

    public static ComponentUI createUI(JComponent c) {
        return new BarreDefilementUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        scrollbar.setOpaque(false);
        scrollbar.setUnitIncrement(18);
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return scrollbar.getOrientation() == JScrollBar.VERTICAL
                ? new Dimension(EPAISSEUR, 48) : new Dimension(48, EPAISSEUR);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return sansBouton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return sansBouton();
    }

    private static JButton sansBouton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle zone) {
        // piste transparente
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle zone) {
        if (zone.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isDragging || isThumbRollover() ? Charte.TEXTE_DOUX : Charte.BORDURE_CHAMP);
        int marge = 2;
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            g2.fillRoundRect(zone.x + marge, zone.y + marge, zone.width - 2 * marge, zone.height - 2 * marge,
                    EPAISSEUR, EPAISSEUR);
        } else {
            g2.fillRoundRect(zone.x + marge, zone.y + marge, zone.width - 2 * marge, zone.height - 2 * marge,
                    EPAISSEUR, EPAISSEUR);
        }
        g2.dispose();
    }
}
