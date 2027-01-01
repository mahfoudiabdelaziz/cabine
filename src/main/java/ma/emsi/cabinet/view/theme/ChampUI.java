package ma.emsi.cabinet.view.theme;

import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;

/**
 * Champs de saisie : texte d'aide grisé quand le champ est vide, et icône facultative à gauche.
 *
 * <pre>champ.putClientProperty(ChampUI.INDICATION, "Rechercher un patient");
 * champ.putClientProperty(ChampUI.ICONE, uneIcone);</pre>
 *
 * <p>La clé {@link #INDICATION} est la même que celle de FlatLaf : le code déjà écrit pour elle fonctionne.</p>
 */
public class ChampUI extends BasicTextFieldUI {

    public static final String INDICATION = "JTextField.placeholderText";
    public static final String ICONE = "JTextField.leadingIcon";
    static final int ECART_ICONE = 8;

    public static ComponentUI createUI(JComponent c) {
        return new ChampUI();
    }

    /** Le texte est dessiné sur une copie : Swing y restreint la zone de dessin à l'intérieur des marges. */
    @Override
    protected void paintSafely(Graphics g) {
        Graphics copie = g.create();
        super.paintSafely(copie);
        copie.dispose();
        peindreAides(g, getComponent());
    }

    /** Variante pour les mots de passe. */
    public static class MotDePasse extends BasicPasswordFieldUI {

        public static ComponentUI createUI(JComponent c) {
            return new MotDePasse();
        }

        @Override
        protected void paintSafely(Graphics g) {
            Graphics copie = g.create();
            super.paintSafely(copie);
            copie.dispose();
            peindreAides(g, getComponent());
        }
    }

    static void peindreAides(Graphics g, JTextComponent champ) {
        Insets marges = champ.getInsets();
        if (champ.getClientProperty(ICONE) instanceof Icon icone) {
            int x = marges.left - icone.getIconWidth() - ECART_ICONE;
            icone.paintIcon(champ, g, Math.max(4, x), (champ.getHeight() - icone.getIconHeight()) / 2);
        }
        if (champ.getDocument().getLength() == 0 && champ.getClientProperty(INDICATION) instanceof String aide) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(champ.getFont());
            g2.setColor(Charte.TEXTE_DOUX);
            FontMetrics fm = g2.getFontMetrics();
            int hauteurUtile = champ.getHeight() - marges.top - marges.bottom;
            int y = marges.top + (hauteurUtile - fm.getHeight()) / 2 + fm.getAscent();
            String texte = ma.emsi.cabinet.view.langue.Traducteur.t(aide);
            int x = champ.getComponentOrientation().isLeftToRight() ? marges.left + 1
                    : champ.getWidth() - marges.right - fm.stringWidth(texte) - 1;     // arabe : à droite, comme la saisie
            g2.drawString(texte, x, y);
            g2.dispose();
        }
    }
}
