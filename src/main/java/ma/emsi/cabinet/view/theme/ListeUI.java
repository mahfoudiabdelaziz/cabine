package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.ComboPopup;

/** Listes déroulantes plates : fond blanc, contour arrondi, chevron discret, liste aérée. */
public class ListeUI extends BasicComboBoxUI {

    private static final int HAUTEUR = 36;

    public static ComponentUI createUI(JComponent c) {
        return new ListeUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        if (comboBox.getBorder() instanceof BordureArrondie) {
            comboBox.setBorder(new BordureArrondie(Charte.ARRONDI_CHAMP, new java.awt.Insets(2, 4, 2, 4), true));
        }
    }

    /** Même hauteur que les champs de saisie, même si l'écran a son propre rendu des lignes. */
    @Override
    public Dimension getMinimumSize(JComponent c) {
        Dimension d = super.getMinimumSize(c);
        int ajout = Math.max(0, HAUTEUR - d.height);                 // la flèche, carrée, s'élargit d'autant
        return new Dimension(d.width + ajout, d.height + ajout);
    }

    @Override
    protected JButton createArrowButton() {
        JButton fleche = new JButton(new Chevron(SwingConstants.SOUTH, 16, Charte.TEXTE_DOUX));
        fleche.setUI(new BasicButtonUI());
        fleche.setName("ComboBox.arrowButton");
        fleche.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 6));
        fleche.setContentAreaFilled(false);
        fleche.setBorderPainted(false);
        fleche.setFocusPainted(false);
        fleche.setOpaque(false);
        fleche.setFocusable(false);
        fleche.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fleche.setPreferredSize(new Dimension(28, 16));
        return fleche;
    }

    @Override
    protected ListCellRenderer<Object> createRenderer() {
        BasicComboBoxRenderer.UIResource rendu = new BasicComboBoxRenderer.UIResource() {
            private static final long serialVersionUID = 1L;
            private final Border marge = BorderFactory.createEmptyBorder(7, 8, 7, 8);

            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur, int index,
                                                          boolean choisi, boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, choisi, focus);
                setBorder(marge);
                return this;
            }
        };
        return rendu;
    }

    @Override
    protected ComboPopup createPopup() {
        return new BasicComboPopup(comboBox) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void configurePopup() {
                super.configurePopup();
                setBorder(BorderFactory.createLineBorder(Charte.BORDURE));
            }

            @Override
            protected void configureList() {
                super.configureList();
                list.setSelectionBackground(Charte.PRIMAIRE_DOUX);
                list.setSelectionForeground(Charte.TEXTE);
            }
        };
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle zone, boolean focus) {
        g.setColor(comboBox.isEnabled() ? comboBox.getBackground() : UIManager.getColor("ComboBox.disabledBackground"));
        g.fillRect(zone.x, zone.y, zone.width, zone.height);
    }

    /** Valeur affichée sans surlignage bleu, même quand la liste a le focus (le contour suffit). */
    @Override
    public void paintCurrentValue(Graphics g, Rectangle zone, boolean focus) {
        ListCellRenderer<Object> rendu = comboBox.getRenderer();
        Component c = rendu.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
        c.setFont(comboBox.getFont());
        if (comboBox.isEnabled()) {
            c.setForeground(comboBox.getForeground());
            c.setBackground(comboBox.getBackground());
        } else {
            c.setForeground(UIManager.getColor("ComboBox.disabledForeground"));
            c.setBackground(UIManager.getColor("ComboBox.disabledBackground"));
        }
        Color fond = c.getBackground();
        if (fond == null) {
            c.setBackground(Charte.SURFACE);
        }
        currentValuePane.paintComponent(g, c, comboBox, zone.x, zone.y, zone.width, zone.height, false);
    }
}
