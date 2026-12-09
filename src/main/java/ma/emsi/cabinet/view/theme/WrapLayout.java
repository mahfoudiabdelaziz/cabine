package ma.emsi.cabinet.view.theme;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * FlowLayout qui passe à la ligne ET annonce la bonne hauteur : sur un petit écran, les boutons
 * descendent sur une deuxième ligne au lieu de se chevaucher ou de disparaître.
 */
public class WrapLayout extends FlowLayout {

    private static final long serialVersionUID = 1L;

    private transient Dimension derniereTaille;

    public WrapLayout(int alignement, int ecartH, int ecartV) {
        super(alignement, ecartH, ecartV);
    }

    /**
     * Après le placement, si le nombre de lignes a changé (fenêtre agrandie ou réduite),
     * on redemande la mise en page des parents pour qu'ils réservent la bonne hauteur.
     */
    @Override
    public void layoutContainer(Container cible) {
        super.layoutContainer(cible);
        Dimension taille = preferredLayoutSize(cible);
        if (!taille.equals(derniereTaille)) {
            boolean premiere = derniereTaille == null;
            derniereTaille = taille;
            if (!premiere || cible.getHeight() < taille.height) {
                SwingUtilities.invokeLater(cible::revalidate);
            }
        }
    }

    @Override
    public Dimension preferredLayoutSize(Container cible) {
        return taille(cible, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container cible) {
        Dimension d = taille(cible, false);
        d.width -= getHgap() + 1;
        return d;
    }

    private Dimension taille(Container cible, boolean preferee) {
        synchronized (cible.getTreeLock()) {
            Container mesure = cible;
            while (mesure.getSize().width == 0 && mesure.getParent() != null) {
                mesure = mesure.getParent();
            }
            int largeurCible = mesure.getSize().width;
            if (largeurCible == 0) {
                largeurCible = Integer.MAX_VALUE;
            }
            Insets marges = cible.getInsets();
            int largeurMax = largeurCible - (marges.left + marges.right + getHgap() * 2);

            Dimension total = new Dimension(0, 0);
            int largeurLigne = 0;
            int hauteurLigne = 0;
            for (Component c : cible.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d = preferee ? c.getPreferredSize() : c.getMinimumSize();
                if (largeurLigne + d.width > largeurMax && largeurLigne > 0) {
                    ajouterLigne(total, largeurLigne, hauteurLigne);
                    largeurLigne = 0;
                    hauteurLigne = 0;
                }
                if (largeurLigne != 0) {
                    largeurLigne += getHgap();
                }
                largeurLigne += d.width;
                hauteurLigne = Math.max(hauteurLigne, d.height);
            }
            ajouterLigne(total, largeurLigne, hauteurLigne);
            total.width += marges.left + marges.right + getHgap() * 2;
            total.height += marges.top + marges.bottom + getVgap() * 2;

            Container defilement = SwingUtilities.getAncestorOfClass(JScrollPane.class, cible);
            if (defilement != null && cible.isValid()) {
                total.width -= getHgap() + 1;
            }
            return total;
        }
    }

    private void ajouterLigne(Dimension total, int largeur, int hauteur) {
        total.width = Math.max(total.width, largeur);
        if (total.height > 0) {
            total.height += getVgap();
        }
        total.height += hauteur;
    }
}
