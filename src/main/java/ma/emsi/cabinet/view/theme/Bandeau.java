package ma.emsi.cabinet.view.theme;

import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Bandeau d'accueil en dégradé (vert d'eau vers bleu), avec deux cercles décoratifs. */
public class Bandeau extends JPanel {

    private static final long serialVersionUID = 1L;

    public Bandeau(LayoutManager disposition) {
        super(disposition);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        putClientProperty(BordureArrondie.FOND, Charte.DEGRADE_DEBUT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int a = Charte.ARRONDI_CARTE * 2;
        g2.setPaint(new GradientPaint(0, 0, Charte.DEGRADE_DEBUT, w, h, Charte.DEGRADE_FIN));
        g2.fillRoundRect(0, 0, w, h, a, a);
        g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, a, a));
        g2.setColor(Charte.alpha(Charte.TEXTE_INVERSE, 22));
        g2.fillOval(w - 230, -90, 260, 260);
        g2.setColor(Charte.alpha(Charte.TEXTE_INVERSE, 14));
        g2.fillOval(w - 120, h - 70, 180, 180);
        g2.dispose();
    }
}
