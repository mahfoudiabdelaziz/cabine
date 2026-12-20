package ma.emsi.cabinet.view.theme;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/** Onglets plats : texte gris, onglet actif souligné de la couleur primaire. */
public class OngletsUI extends BasicTabbedPaneUI {

    public static ComponentUI createUI(JComponent c) {
        return new OngletsUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        tabInsets = new Insets(8, 14, 10, 14);
        selectedTabPadInsets = new Insets(0, 0, 0, 0);
        tabAreaInsets = new Insets(0, 0, 0, 0);
        contentBorderInsets = new Insets(10, 0, 0, 0);
        tabPane.setOpaque(false);
    }

    @Override
    protected int calculateTabHeight(int placement, int index, int hauteurPolice) {
        return super.calculateTabHeight(placement, index, hauteurPolice) + 2;
    }

    @Override
    protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h, boolean choisi) {
        // fond transparent
    }

    @Override
    protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h, boolean choisi) {
        if (choisi) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Charte.PRIMAIRE);
            g2.fillRoundRect(x + 6, y + h - 3, w - 12, 3, 3, 3);
            g2.dispose();
        }
    }

    @Override
    protected void paintContentBorder(Graphics g, int placement, int index) {
        Rectangle zone = tabPane.getBounds();
        int y = calculateTabAreaHeight(placement, runCount, maxTabHeight);
        g.setColor(Charte.BORDURE);
        g.fillRect(0, y - 1, zone.width, 1);
    }

    @Override
    protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] zones, int index,
                                       Rectangle icone, Rectangle texte, boolean choisi) {
        // pas de cadre de focus
    }

    @Override
    protected void paintText(Graphics g, int placement, Font police, FontMetrics fm, int index,
                             String titre, Rectangle zone, boolean choisi) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(choisi ? police.deriveFont(Font.BOLD) : police);
        g2.setColor(!tabPane.isEnabledAt(index) ? Charte.BORDURE_CHAMP : choisi ? Charte.PRIMAIRE : Charte.TEXTE_DOUX);
        g2.drawString(titre, zone.x, zone.y + fm.getAscent());
    }
}
