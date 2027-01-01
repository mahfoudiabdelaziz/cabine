package ma.emsi.cabinet.view.dentaire;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/** Petit carré de couleur pour la légende et les boutons des faces ; bordure épaisse ou croix en option. */
final class CarreCouleur implements Icon {

    private final int taille;
    private final Color fond;
    private final Color bord;
    private final boolean bordEpais;
    private final boolean croix;

    CarreCouleur(int taille, Color fond, Color bord, boolean bordEpais, boolean croix) {
        this.taille = taille;
        this.fond = fond;
        this.bord = bord;
        this.bordEpais = bordEpais;
        this.croix = croix;
    }

    static CarreCouleur plein(Color fond) {
        return new CarreCouleur(14, fond, CouleursDentaires.CONTOUR, false, false);
    }

    @Override
    public void paintIcon(Component c, Graphics g0, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D r = new RoundRectangle2D.Double(x + 1, y + 1, taille - 2.0, taille - 2.0, 4, 4);
        g.setColor(fond);
        g.fill(r);
        g.setColor(bord);
        g.setStroke(new BasicStroke(bordEpais ? 2.4f : 1f));
        g.draw(r);
        if (croix) {
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new Line2D.Double(x + 3, y + 3, x + taille - 3.0, y + taille - 3.0));
            g.draw(new Line2D.Double(x + taille - 3.0, y + 3, x + 3, y + taille - 3.0));
        }
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return taille;
    }

    @Override
    public int getIconHeight() {
        return taille;
    }
}
