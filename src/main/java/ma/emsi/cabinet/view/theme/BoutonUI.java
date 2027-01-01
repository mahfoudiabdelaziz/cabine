package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;

/**
 * Dessin de tous les boutons de l'application : coins arrondis, survol, état désactivé.
 *
 * <p>La variante se choisit avec {@code bouton.putClientProperty(BoutonUI.VARIANTE, ...)} :</p>
 * <ul>
 *   <li>{@link #PRIMAIRE} : fond plein (couleur de fond du bouton, sinon la couleur primaire) ;</li>
 *   <li>{@link #SECONDAIRE} : fond blanc et contour fin ;</li>
 *   <li>{@link #FANTOME} : sans fond, pour les actions discrètes ;</li>
 *   <li>{@link #DANGER} : fond rouge, pour une suppression ;</li>
 *   <li>{@link #MENU} : entrée du menu latéral, en dégradé quand {@link #ACTIF} vaut {@code true}.</li>
 * </ul>
 * <p>Sans variante : un bouton dont le code a choisi la couleur de fond est primaire, les autres sont secondaires ;
 * un bouton dont le code a retiré le fond ({@code setContentAreaFilled(false)}) reste sans fond.</p>
 */
public class BoutonUI extends BasicButtonUI {

    public static final String VARIANTE = "ds.variante";
    public static final String ACTIF = "ds.actif";
    public static final String PRIMAIRE = "primaire";
    public static final String SECONDAIRE = "secondaire";
    public static final String FANTOME = "fantome";
    public static final String DANGER = "danger";
    public static final String MENU = "menu";
    /** Bouton sans fond voulu par le code ({@code setContentAreaFilled(false)}) : seul le contenu est dessiné. */
    public static final String NU = "nu";

    private static final BoutonUI INSTANCE = new BoutonUI();

    public static ComponentUI createUI(JComponent c) {
        return INSTANCE;
    }

    @Override
    protected void installDefaults(AbstractButton b) {
        super.installDefaults(b);
        LookAndFeel.installProperty(b, "opaque", Boolean.FALSE);
        LookAndFeel.installProperty(b, "rolloverEnabled", Boolean.TRUE);
        b.setFocusPainted(false);
        b.setIconTextGap(8);
        Border bordure = b.getBorder();
        if (bordure == null || bordure instanceof UIResource) {
            b.setBorder(new BorderUIResource.EmptyBorderUIResource(9, 16, 9, 16));
        }
        if (b.getCursor().getType() == Cursor.DEFAULT_CURSOR) {
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        peindreFond(g2, b);
        g2.dispose();
        super.paint(g, c);
    }

    private static void peindreFond(Graphics2D g, AbstractButton b) {
        if (NU.equals(variante(b))) {
            return;
        }
        ButtonModel m = b.getModel();
        int w = b.getWidth();
        int h = b.getHeight();
        int arrondi = Charte.ARRONDI_BOUTON * 2;
        String variante = variante(b);
        boolean survol = m.isRollover() && b.isEnabled();
        boolean appui = m.isArmed() && m.isPressed();

        switch (variante) {
            case MENU -> {
                if (Boolean.TRUE.equals(b.getClientProperty(ACTIF))) {
                    g.setPaint(new GradientPaint(0, 0, Charte.DEGRADE_DEBUT, w, h, Charte.DEGRADE_FIN));
                    g.fillRoundRect(0, 0, w, h, arrondi, arrondi);
                } else if (survol) {
                    g.setColor(Charte.SURVOL);
                    g.fillRoundRect(0, 0, w, h, arrondi, arrondi);
                }
            }
            case FANTOME -> {
                if (survol || appui) {
                    g.setColor(appui ? Charte.BORDURE : Charte.SURVOL);
                    g.fillRoundRect(0, 0, w, h, arrondi, arrondi);
                }
            }
            case SECONDAIRE -> {
                g.setColor(appui ? Charte.BORDURE : survol ? Charte.SURVOL : Charte.SURFACE);
                g.fillRoundRect(0, 0, w - 1, h - 1, arrondi, arrondi);
                g.setColor(b.isEnabled() ? Charte.BORDURE_CHAMP : Charte.BORDURE);
                g.drawRoundRect(0, 0, w - 1, h - 1, arrondi, arrondi);
            }
            default -> {
                Color fond = DANGER.equals(variante) ? Charte.ROUGE : couleurPrimaire(b);
                if (!b.isEnabled()) {
                    fond = Charte.alpha(fond, 110);
                } else if (appui) {
                    fond = assombrir(fond, 0.80f);
                } else if (survol) {
                    fond = assombrir(fond, 0.90f);
                }
                g.setColor(fond);
                g.fillRoundRect(0, 0, w, h, arrondi, arrondi);
            }
        }
    }

    @Override
    protected void paintText(Graphics g, AbstractButton b, Rectangle zone, String texte) {
        FontMetrics fm = b.getFontMetrics(b.getFont());
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(couleurTexte(b));
        int index = b.getDisplayedMnemonicIndex();
        BasicGraphicsUtils.drawStringUnderlineCharAt(g2, texte, index, zone.x, zone.y + fm.getAscent());
    }

    @Override
    protected void paintFocus(Graphics g, AbstractButton b, Rectangle vue, Rectangle texte, Rectangle icone) {
        // pas de cadre pointillé : le survol et le contour suffisent
    }

    @Override
    protected void paintButtonPressed(Graphics g, AbstractButton b) {
        // l'appui est déjà dessiné par le fond
    }

    /** Couleur du texte : celle choisie par le code, sinon celle qui va avec la variante. */
    private static Color couleurTexte(AbstractButton b) {
        String variante = variante(b);
        Color choisie = b.getForeground();
        boolean imposee = choisie != null && !(choisie instanceof UIResource);
        Color c;
        if (MENU.equals(variante)) {
            c = Boolean.TRUE.equals(b.getClientProperty(ACTIF)) ? Charte.TEXTE_INVERSE
                    : imposee ? choisie : Charte.TEXTE_MOYEN;
        } else if (imposee) {
            c = choisie;
        } else {
            c = switch (variante) {
                case PRIMAIRE, DANGER -> Charte.TEXTE_INVERSE;
                case FANTOME -> Charte.PRIMAIRE;
                default -> Charte.TEXTE_MOYEN;
            };
        }
        return b.isEnabled() ? c : Charte.alpha(c, 130);
    }

    private static String variante(AbstractButton b) {
        Object v = b.getClientProperty(VARIANTE);
        if (v instanceof String s) {
            return s;
        }
        if (!b.isContentAreaFilled()) {
            return NU;
        }
        if (b instanceof JButton j && j.isDefaultButton()
                && SwingUtilities.getAncestorOfClass(JOptionPane.class, b) != null) {
            return PRIMAIRE;                                    // « Oui » ou « OK » d'une boîte de dialogue standard
        }
        Color fond = b.getBackground();
        if (fond == null || fond instanceof UIResource || presqueBlanc(fond)) {
            return SECONDAIRE;
        }
        return PRIMAIRE;
    }

    private static Color couleurPrimaire(AbstractButton b) {
        Color fond = b.getBackground();
        return fond == null || fond instanceof UIResource || presqueBlanc(fond) ? Charte.PRIMAIRE : fond;
    }

    private static boolean presqueBlanc(Color c) {
        return c.getRed() > 235 && c.getGreen() > 235 && c.getBlue() > 235;
    }

    private static Color assombrir(Color c, float facteur) {
        return new Color(Math.round(c.getRed() * facteur), Math.round(c.getGreen() * facteur),
                Math.round(c.getBlue() * facteur), c.getAlpha());
    }
}
