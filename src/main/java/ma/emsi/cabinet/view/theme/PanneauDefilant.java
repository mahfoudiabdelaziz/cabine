package ma.emsi.cabinet.view.theme;

import java.awt.Dimension;
import java.awt.Rectangle;

import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * Panneau à mettre dans un JScrollPane : il prend toujours la largeur visible et ne défile qu'en hauteur
 * (pas de barre horizontale qui coupe un formulaire en deux).
 */
public class PanneauDefilant extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle zone, int orientation, int direction) {
        return 20;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle zone, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? zone.height - 40 : zone.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
