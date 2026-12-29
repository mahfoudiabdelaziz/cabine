package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.UIResource;

/**
 * Contour arrondi des champs de saisie, listes et zones défilantes.
 *
 * <p>Les coins hors de l'arrondi sont repeints avec la couleur du conteneur : le champ paraît
 * arrondi même si Swing le dessine rectangulaire. Le contour passe à la couleur primaire quand le
 * champ a le focus.</p>
 */
public class BordureArrondie extends AbstractBorder implements UIResource {

    private static final long serialVersionUID = 1L;

    /** Propriété posée sur un panneau qui se dessine lui-même (carte blanche, bandeau) : sa couleur de fond réelle. */
    public static final String FOND = "ds.fond";

    private final int arrondi;
    private final Insets marges;
    private final boolean suitLeFocus;

    public BordureArrondie(int arrondi, Insets marges, boolean suitLeFocus) {
        this.arrondi = arrondi;
        this.marges = marges;
        this.suitLeFocus = suitLeFocus;
    }

    public static BordureArrondie champ() {
        return new BordureArrondie(Charte.ARRONDI_CHAMP, new Insets(8, 12, 8, 12), true);
    }

    public static BordureArrondie zone() {
        return new BordureArrondie(Charte.ARRONDI_CHAMP + 2, new Insets(4, 4, 4, 4), false);
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D forme = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1f, h - 1f, arrondi * 2f, arrondi * 2f);

        Color fondParent = fondDuConteneur(c);
        if (fondParent != null) {
            Area coins = new Area(new Rectangle2D.Float(x, y, w, h));
            coins.subtract(new Area(forme));
            g2.setColor(fondParent);
            g2.fill(coins);
        }
        g2.setColor(couleurContour(c));
        g2.draw(forme);
        g2.dispose();
    }

    private Color couleurContour(Component c) {
        if (!c.isEnabled()) {
            return Charte.BORDURE;
        }
        if (suitLeFocus && c.hasFocus()) {
            return Charte.PRIMAIRE;
        }
        return suitLeFocus ? Charte.BORDURE_CHAMP : Charte.BORDURE;
    }

    /** Couleur réellement visible derrière le composant : celle d'un panneau dessiné, sinon du premier parent opaque. */
    static Color fondDuConteneur(Component c) {
        Container p = c.getParent();
        while (p != null) {
            if (p instanceof JComponent jc && jc.getClientProperty(FOND) instanceof Color couleur) {
                return couleur;
            }
            if (p.isOpaque() && !(p instanceof JScrollPane)) {
                return p.getBackground();
            }
            p = p.getParent();
        }
        return null;
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        int gauche = marges.left;
        if (c instanceof JComponent jc && jc.getClientProperty(ChampUI.ICONE) instanceof Icon icone) {
            gauche += icone.getIconWidth() + ChampUI.ECART_ICONE;     // place de l'icône dessinée par ChampUI
        }
        insets.set(marges.top, gauche, marges.bottom, marges.right);
        return insets;
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}
