package ma.emsi.cabinet.view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.Icon;
import javax.swing.SwingConstants;

/** Petite flèche en chevron (listes déroulantes, sélecteurs de date). */
public final class Chevron implements Icon {

    private final int direction;
    private final int taille;
    private final Color couleur;

    public Chevron(int direction, int taille, Color couleur) {
        this.direction = direction;
        this.taille = taille;
        this.couleur = couleur;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c != null && !c.isEnabled() ? Charte.BORDURE_CHAMP : couleur);
        g2.setStroke(new BasicStroke(Math.max(1.5f, taille / 7f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        float s = taille;
        Path2D p = new Path2D.Float();
        if (direction == SwingConstants.NORTH) {
            p.moveTo(x + s * 0.25f, y + s * 0.62f);
            p.lineTo(x + s * 0.5f, y + s * 0.38f);
            p.lineTo(x + s * 0.75f, y + s * 0.62f);
        } else {
            p.moveTo(x + s * 0.25f, y + s * 0.38f);
            p.lineTo(x + s * 0.5f, y + s * 0.62f);
            p.lineTo(x + s * 0.75f, y + s * 0.38f);
        }
        g2.draw(p);
        g2.dispose();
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
