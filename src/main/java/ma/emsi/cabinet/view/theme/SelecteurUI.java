package ma.emsi.cabinet.view.theme;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.SwingConstants;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicSpinnerUI;

/** Sélecteurs (dates, nombres) : même contour que les champs, petites flèches en chevron. */
public class SelecteurUI extends BasicSpinnerUI {

    public static ComponentUI createUI(JComponent c) {
        return new SelecteurUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        if (spinner.getBorder() instanceof BordureArrondie) {
            spinner.setBorder(new BordureArrondie(Charte.ARRONDI_CHAMP, new Insets(4, 10, 4, 4), true));
        }
    }

    @Override
    protected Component createNextButton() {
        JButton b = fleche(SwingConstants.NORTH, "Spinner.nextButton");
        installNextButtonListeners(b);
        return b;
    }

    @Override
    protected Component createPreviousButton() {
        JButton b = fleche(SwingConstants.SOUTH, "Spinner.previousButton");
        installPreviousButtonListeners(b);
        return b;
    }

    private static JButton fleche(int direction, String nom) {
        JButton b = new JButton(new Chevron(direction, 12, Charte.TEXTE_DOUX));
        b.setUI(new BasicButtonUI());
        b.setName(nom);
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setFocusable(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(18, 12));
        return b;
    }

    @Override
    protected JComponent createEditor() {
        JComponent editeur = super.createEditor();
        if (editeur instanceof JSpinner.DefaultEditor d) {
            d.getTextField().setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
            d.getTextField().setHorizontalAlignment(SwingConstants.LEADING);
        }
        return editeur;
    }

    @Override
    protected void replaceEditor(JComponent ancien, JComponent nouveau) {
        super.replaceEditor(ancien, nouveau);
        if (nouveau instanceof JSpinner.DefaultEditor d) {
            d.getTextField().setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
            d.getTextField().setHorizontalAlignment(SwingConstants.LEADING);
        }
    }
}
