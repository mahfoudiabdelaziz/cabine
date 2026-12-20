package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Carte blanche aux coins arrondis, avec une ombre douce : le bloc de base des écrans
 * (statistiques, listes, formulaires).
 */
public class PanneauCarte extends JPanel {

    private static final long serialVersionUID = 1L;
    /** Place laissée sous la carte pour l'ombre. */
    private static final int OMBRE = 3;

    private Color fond = Charte.SURFACE;
    private boolean contour = true;

    public PanneauCarte(LayoutManager disposition) {
        this(disposition, 18);
    }

    public PanneauCarte(LayoutManager disposition, int marge) {
        super(disposition);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(marge, marge, marge + OMBRE, marge));
        putClientProperty(BordureArrondie.FOND, fond);
    }

    /** Couleur de la carte (blanc par défaut). */
    public PanneauCarte fond(Color couleur) {
        fond = couleur;
        putClientProperty(BordureArrondie.FOND, couleur);
        repaint();
        return this;
    }

    public PanneauCarte sansContour() {
        contour = false;
        repaint();
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight() - OMBRE;
        int a = Charte.ARRONDI_CARTE * 2;
        g2.setColor(Charte.alpha(Charte.OMBRE, 8));
        g2.fillRoundRect(0, 3, w, h, a, a);
        g2.setColor(Charte.alpha(Charte.OMBRE, 10));
        g2.fillRoundRect(0, 1, w, h, a, a);
        g2.setColor(fond);
        g2.fillRoundRect(0, 0, w, h, a, a);
        if (contour) {
            g2.setColor(Charte.alpha(Charte.BORDURE, 200));
            g2.drawRoundRect(0, 0, w - 1, h - 1, a, a);
        }
        g2.dispose();
    }
}
