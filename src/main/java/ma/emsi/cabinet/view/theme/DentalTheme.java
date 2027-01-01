package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.IconUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;

/**
 * Thème Swing de DentalSoft, installé une seule fois au démarrage par {@code Main}.
 *
 * <p>Swing pur, sans bibliothèque externe : on part du look-and-feel Metal fourni par le JDK,
 * on lui donne les couleurs et la police de la {@link Charte}, puis on remplace le dessin des
 * composants qui faisaient « vieux Swing » (boutons, barres de défilement, onglets, listes
 * déroulantes, sélecteurs de date, contours des champs).</p>
 */
public final class DentalTheme {

    private static boolean installe;

    private DentalTheme() {
    }

    /** Réinstalle le thème avec la police de la nouvelle langue (l'arabe demande une police arabe). */
    public static synchronized void reinstaller() {
        Charte.reinitialiser();
        installe = false;
        installer();
    }

    public static synchronized void installer() {
        if (installe) {
            return;
        }
        installe = true;
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        MetalLookAndFeel.setCurrentTheme(new ThemeMetal());
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException e) {
            return;                                   // apparence par défaut de Swing
        }
        UIDefaults d = UIManager.getLookAndFeelDefaults();
        polices(d);
        couleurs(d);
        dessins(d);
        bordures(d);
        repeindreAuFocus();
    }

    /** Une seule famille de police partout, taille de base 14 px. */
    private static void polices(UIDefaults d) {
        FontUIResource normale = new FontUIResource(Charte.texte());
        List<Object> cles = new ArrayList<>();
        for (Object cle : d.keySet()) {
            if (cle instanceof String s && s.endsWith(".font")) {
                cles.add(cle);
            }
        }
        cles.forEach(cle -> d.put(cle, normale));
        d.put("Button.font", new FontUIResource(Charte.police(Font.BOLD, 13)));
        d.put("ToggleButton.font", new FontUIResource(Charte.police(Font.BOLD, 13)));
        d.put("TableHeader.font", new FontUIResource(Charte.police(Font.BOLD, 12)));
        d.put("TabbedPane.font", new FontUIResource(Charte.police(Font.PLAIN, 14)));
        d.put("ToolTip.font", new FontUIResource(Charte.police(Font.PLAIN, 12)));
        d.put("TitledBorder.font", new FontUIResource(Charte.police(Font.BOLD, 13)));
    }

    private static void couleurs(UIDefaults d) {
        ColorUIResource fond = c(Charte.FOND);
        ColorUIResource surface = c(Charte.SURFACE);
        ColorUIResource texte = c(Charte.TEXTE);
        ColorUIResource selection = c(Charte.PRIMAIRE_DOUX);

        d.put("Panel.background", fond);
        d.put("Panel.foreground", texte);
        d.put("Label.foreground", texte);
        d.put("Label.disabledForeground", c(Charte.TEXTE_DOUX));
        d.put("control", fond);
        d.put("Viewport.background", surface);
        d.put("ScrollPane.background", surface);
        d.put("OptionPane.background", fond);
        d.put("OptionPane.messageForeground", texte);
        d.put("SplitPane.background", fond);
        d.put("TabbedPane.background", fond);
        d.put("TabbedPane.foreground", c(Charte.TEXTE_DOUX));
        d.put("CheckBox.background", fond);
        d.put("CheckBox.foreground", texte);
        d.put("RadioButton.foreground", texte);

        for (String champ : List.of("TextField", "PasswordField", "FormattedTextField", "TextArea",
                "EditorPane", "TextPane")) {
            d.put(champ + ".background", surface);
            d.put(champ + ".foreground", texte);
            d.put(champ + ".caretForeground", c(Charte.PRIMAIRE));
            d.put(champ + ".selectionBackground", selection);
            d.put(champ + ".selectionForeground", texte);
            d.put(champ + ".inactiveForeground", c(Charte.TEXTE_DOUX));
            d.put(champ + ".inactiveBackground", c(Charte.SURFACE_ALTERNEE));
            d.put(champ + ".margin", new InsetsUIResource(0, 0, 0, 0));
        }
        d.put("TextArea.margin", new InsetsUIResource(6, 8, 6, 8));

        d.put("Table.background", surface);
        d.put("Table.foreground", texte);
        d.put("Table.gridColor", c(Charte.BORDURE));
        d.put("Table.selectionBackground", selection);
        d.put("Table.selectionForeground", texte);
        d.put("Table.rowHeight", Charte.HAUTEUR_LIGNE_TABLEAU);
        d.put("Table.focusCellBackground", selection);
        d.put("TableHeader.background", c(Charte.SURFACE_ALTERNEE));
        d.put("TableHeader.foreground", c(Charte.TEXTE_DOUX));

        d.put("List.background", surface);
        d.put("List.foreground", texte);
        d.put("List.selectionBackground", selection);
        d.put("List.selectionForeground", texte);
        d.put("Spinner.background", surface);
        d.put("Spinner.foreground", texte);
        d.put("ComboBox.background", surface);
        d.put("ComboBox.foreground", texte);
        d.put("ComboBox.selectionBackground", selection);
        d.put("ComboBox.selectionForeground", texte);
        d.put("ComboBox.disabledBackground", c(Charte.SURFACE_ALTERNEE));
        d.put("ComboBox.disabledForeground", c(Charte.TEXTE_DOUX));

        d.put("ToolTip.background", c(Charte.TEXTE));
        d.put("ToolTip.foreground", c(Charte.TEXTE_INVERSE));
        d.put("PopupMenu.background", surface);
        d.put("MenuItem.background", surface);
        d.put("MenuItem.selectionBackground", selection);
        d.put("MenuItem.selectionForeground", texte);
        d.put("Separator.foreground", c(Charte.BORDURE));
        d.put("Separator.background", surface);
        d.put("ProgressBar.foreground", c(Charte.PRIMAIRE));
        d.put("ProgressBar.background", c(Charte.BORDURE));
    }

    /** Composants redessinés par nos propres classes. */
    private static void dessins(UIDefaults d) {
        d.put("ButtonUI", BoutonUI.class.getName());
        d.put("ScrollBarUI", BarreDefilementUI.class.getName());
        d.put("TabbedPaneUI", OngletsUI.class.getName());
        d.put("ComboBoxUI", ListeUI.class.getName());
        d.put("SpinnerUI", SelecteurUI.class.getName());
        d.put("TableUI", TableauUI.class.getName());
        d.put("TextFieldUI", ChampUI.class.getName());
        d.put("PasswordFieldUI", ChampUI.MotDePasse.class.getName());
        d.put("Spinner.editorBorderPainted", Boolean.FALSE);
        d.put("Spinner.editorAlignment", SwingConstants.LEADING);
        d.put("Button.margin", new InsetsUIResource(9, 16, 9, 16));
        d.put("TabbedPane.contentOpaque", Boolean.FALSE);
        d.put("TabbedPane.tabsOverlapBorder", Boolean.TRUE);
        d.put("SplitPaneUI", BasicSplitPaneUI.class.getName());                 // séparateur sans motif
        d.put("SplitPane.dividerSize", 10);
        d.put("OptionPane.buttonOrientation", SwingConstants.RIGHT);
        d.put("OptionPane.informationIcon", pictoDialogue(Symbol.CHECK, Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX));
        d.put("OptionPane.questionIcon", pictoDialogue(Symbol.ABOUT, Charte.BLEU, Charte.BLEU_DOUX));
        d.put("OptionPane.warningIcon", pictoDialogue(Symbol.EMERGENCY, Charte.ORANGE, Charte.ORANGE_DOUX));
        d.put("OptionPane.errorIcon", pictoDialogue(Symbol.CANCEL_CIRCLE, Charte.ROUGE, Charte.ROUGE_DOUX));
    }

    /** Icône des boîtes de dialogue standard (JOptionPane), dans le même style que les cartes. */
    private static IconUIResource pictoDialogue(Symbol symbole, Color couleur, Color fond) {
        return new IconUIResource(Pictos.badge(Theme.symbol(symbole, 24, couleur), fond, 46));
    }

    private static void bordures(UIDefaults d) {
        for (String champ : List.of("TextField", "PasswordField", "FormattedTextField")) {
            d.put(champ + ".border", BordureArrondie.champ());
        }
        d.put("Spinner.border", BordureArrondie.champ());
        d.put("ComboBox.border", BordureArrondie.champ());
        d.put("ScrollPane.border", BordureArrondie.zone());
        d.put("Table.scrollPaneBorder", BordureArrondie.zone());
        d.put("TextArea.border", new BorderUIResource.EmptyBorderUIResource(0, 0, 0, 0));

        Border cellule = new BorderUIResource.EmptyBorderUIResource(0, 12, 0, 12);
        d.put("Table.cellNoFocusBorder", cellule);
        d.put("Table.focusCellHighlightBorder", cellule);
        d.put("Table.focusSelectedCellHighlightBorder", cellule);
        d.put("TableHeader.cellBorder", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12))));
        d.put("List.focusCellHighlightBorder", new BorderUIResource.EmptyBorderUIResource(2, 8, 2, 8));
        d.put("List.cellNoFocusBorder", new BorderUIResource.EmptyBorderUIResource(2, 8, 2, 8));

        d.put("ToolTip.border", new BorderUIResource.EmptyBorderUIResource(6, 10, 6, 10));
        d.put("PopupMenu.border", new BorderUIResource.LineBorderUIResource(Charte.BORDURE));
        d.put("SplitPane.border", new BorderUIResource.EmptyBorderUIResource(0, 0, 0, 0));
        d.put("SplitPaneDivider.border", new BorderUIResource.EmptyBorderUIResource(0, 0, 0, 0));
        d.put("TitledBorder.border", new BorderUIResource.LineBorderUIResource(Charte.BORDURE));
        d.put("TitledBorder.titleColor", c(Charte.TEXTE_MOYEN));
        d.put("CheckBox.border", new BorderUIResource.EmptyBorderUIResource(2, 2, 2, 2));
        d.put("TabbedPane.contentBorderInsets", new InsetsUIResource(10, 0, 0, 0));
        d.put("TabbedPane.tabAreaInsets", new InsetsUIResource(0, 0, 0, 0));
        d.put("TabbedPane.selectedTabPadInsets", new InsetsUIResource(0, 0, 0, 0));
        d.put("TabbedPane.tabInsets", new InsetsUIResource(8, 14, 10, 14));
        d.put("OptionPane.buttonPadding", 8);
        d.put("OptionPane.border", new BorderUIResource.EmptyBorderUIResource(new Insets(18, 20, 14, 20)));
    }

    /** Le contour des champs change de couleur avec le focus : il faut le redessiner à chaque changement. */
    private static void repeindreAuFocus() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("permanentFocusOwner", e -> {
            repeindre(e.getOldValue());
            repeindre(e.getNewValue());
        });
    }

    private static void repeindre(Object composant) {
        if (composant instanceof JComponent c) {
            c.repaint();
            Component parent = c.getParent();
            if (parent instanceof JComponent p && (p.getBorder() instanceof BordureArrondie)) {
                p.repaint();                          // éditeur d'un JSpinner ou d'une liste éditable
            } else if (parent != null && parent.getParent() instanceof JComponent gp
                    && gp.getBorder() instanceof BordureArrondie) {
                gp.repaint();
            }
        }
    }

    private static ColorUIResource c(Color couleur) {
        return new ColorUIResource(couleur);
    }

    /** Couleurs de base données à Metal, pour les composants que nous ne redessinons pas. */
    private static final class ThemeMetal extends DefaultMetalTheme {

        private final FontUIResource police = new FontUIResource(Charte.texte());

        @Override
        public String getName() {
            return "DentalSoft";
        }

        @Override
        protected ColorUIResource getPrimary1() {
            return c(Charte.PRIMAIRE);
        }

        @Override
        protected ColorUIResource getPrimary2() {
            return c(Charte.BORDURE_CHAMP);
        }

        @Override
        protected ColorUIResource getPrimary3() {
            return c(Charte.PRIMAIRE_DOUX);
        }

        @Override
        protected ColorUIResource getSecondary1() {
            return c(Charte.BORDURE_CHAMP);
        }

        @Override
        protected ColorUIResource getSecondary2() {
            return c(Charte.BORDURE);
        }

        @Override
        protected ColorUIResource getSecondary3() {
            return c(Charte.FOND);
        }

        @Override
        public FontUIResource getControlTextFont() {
            return police;
        }

        @Override
        public FontUIResource getSystemTextFont() {
            return police;
        }

        @Override
        public FontUIResource getUserTextFont() {
            return police;
        }

        @Override
        public FontUIResource getMenuTextFont() {
            return police;
        }

        @Override
        public FontUIResource getWindowTitleFont() {
            return new FontUIResource(Charte.police(Font.BOLD, 14));
        }

        @Override
        public FontUIResource getSubTextFont() {
            return new FontUIResource(Charte.police(Font.PLAIN, 12));
        }
    }
}
