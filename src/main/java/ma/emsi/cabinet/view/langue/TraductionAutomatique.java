package ma.emsi.cabinet.view.langue;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ContainerEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeListener;

import javax.swing.AbstractButton;
import javax.swing.CellRendererPane;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListCellRenderer;
import javax.swing.event.TableColumnModelEvent;
import javax.swing.event.TableColumnModelListener;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/**
 * Traduit automatiquement tous les écrans, sans modifier le code de chaque module.
 *
 * <p>Un écouteur global de Swing (AWTEventListener) voit chaque fenêtre qui s'ouvre et chaque composant ajouté :
 * il traduit les textes fixes (étiquettes, boutons, onglets, titres, infobulles) et enveloppe les « renderers » des
 * tableaux et des listes déroulantes, qui traduisent alors les valeurs affichées (états, catégories…).
 * Un écouteur de propriété retraduit un texte changé plus tard (messages d'erreur, compteurs).
 * Les champs de saisie ne sont jamais traduits : ce sont les données de l'utilisateur.</p>
 *
 * <p>En arabe, chaque fenêtre est mise de droite à gauche, et les zones BorderLayout gauche et droite sont
 * échangées (le menu passe à droite). Un composant marqué {@link #SENS_FIXE} garde son sens (schéma dentaire).</p>
 */
public final class TraductionAutomatique {

    /** Propriété client : ce composant garde le sens gauche-droite même en arabe. */
    public static final String SENS_FIXE = "langue.sensFixe";
    private static final String TRAITE = "langue.traite";
    private static final String EN_COURS = "langue.enCours";
    private static final String MIROIR = "langue.miroir";
    private static boolean installee;

    private TraductionAutomatique() {
    }

    /** À appeler une fois au démarrage, avant d'ouvrir la première fenêtre. */
    public static synchronized void installer() {
        if (installee) {
            return;
        }
        installee = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(e -> {
            if (Traducteur.langue() == Langue.FRANCAIS) {
                return;
            }
            if (e.getID() == WindowEvent.WINDOW_OPENED) {
                traiterFenetre(((WindowEvent) e).getWindow());
            } else if (e.getID() == ContainerEvent.COMPONENT_ADDED) {
                ContainerEvent c = (ContainerEvent) e;
                if (c.getContainer() instanceof CellRendererPane) {
                    return;                                  // composants de dessin des tableaux : déjà traduits
                }
                traiterArbre(c.getChild());
                if (c.getContainer() instanceof JTabbedPane onglets) {
                    traduireOnglets(onglets);
                }
                if (Traducteur.langue().droiteAGauche()) {    // le drapeau MIROIR évite un double échange
                    orienter(c.getChild());
                    miroirAjout(c.getContainer(), c.getChild());
                }
            }
        }, AWTEvent.WINDOW_EVENT_MASK | AWTEvent.CONTAINER_EVENT_MASK);
    }

    private static void traiterFenetre(Window w) {
        if (w instanceof Frame f) {
            f.setTitle(Traducteur.t(f.getTitle()));
        } else if (w instanceof Dialog d) {
            d.setTitle(Traducteur.t(d.getTitle()));
        }
        traiterArbre(w);
        if (Traducteur.langue().droiteAGauche()) {
            orienter(w);
        }
        w.validate();
        w.repaint();
    }

    private static void traiterArbre(Component c) {
        traiter(c);
        if (c instanceof Container conteneur) {
            for (Component enfant : conteneur.getComponents()) {
                traiterArbre(enfant);
            }
        }
    }

    private static void traiter(Component c) {
        if (!(c instanceof JComponent jc) || Boolean.TRUE.equals(jc.getClientProperty(TRAITE))) {
            return;
        }
        jc.putClientProperty(TRAITE, Boolean.TRUE);
        traduireBordure(jc.getBorder());
        traduireInfobulle(jc);
        jc.addPropertyChangeListener("ToolTipText", e -> traduireInfobulle(jc));
        if (jc instanceof JLabel l) {
            l.setText(Traducteur.t(l.getText()));
            l.addPropertyChangeListener("text", retraduire(() -> l.getText(), l::setText, l));
        } else if (jc instanceof AbstractButton b) {
            b.setText(Traducteur.t(b.getText()));
            b.addPropertyChangeListener("text", retraduire(() -> b.getText(), b::setText, b));
        } else if (jc instanceof JTabbedPane onglets) {
            traduireOnglets(onglets);
        } else if (jc instanceof JTable table) {
            envelopper(table);
        } else if (jc instanceof JComboBox<?> liste) {
            envelopper(liste);
            liste.addPropertyChangeListener("renderer", e -> envelopper(liste));
        } else if (jc instanceof JList<?> liste) {
            envelopper(liste);
            liste.addPropertyChangeListener("cellRenderer", e -> envelopper(liste));
        }
    }

    /** Écouteur qui retraduit un texte changé par le code ; ignore le changement qu'il provoque lui-même. */
    private static PropertyChangeListener retraduire(java.util.function.Supplier<String> lire,
                                                     java.util.function.Consumer<String> ecrire, JComponent c) {
        return e -> {
            if (Traducteur.langue() == Langue.FRANCAIS || Boolean.TRUE.equals(c.getClientProperty(EN_COURS))) {
                return;
            }
            String texte = lire.get();
            String traduit = Traducteur.t(texte);
            if (traduit != null && !traduit.equals(texte)) {
                c.putClientProperty(EN_COURS, Boolean.TRUE);
                try {
                    ecrire.accept(traduit);
                } finally {
                    c.putClientProperty(EN_COURS, null);
                }
            }
        };
    }

    private static void traduireInfobulle(JComponent c) {
        String infobulle = c.getToolTipText();
        String traduit = Traducteur.t(infobulle);
        if (infobulle != null && !infobulle.equals(traduit) && !Boolean.TRUE.equals(c.getClientProperty(EN_COURS))) {
            c.putClientProperty(EN_COURS, Boolean.TRUE);
            try {
                c.setToolTipText(traduit);
            } finally {
                c.putClientProperty(EN_COURS, null);
            }
        }
    }

    private static void traduireBordure(Border b) {
        if (b instanceof TitledBorder t) {
            t.setTitle(Traducteur.t(t.getTitle()));
        } else if (b instanceof CompoundBorder c) {
            traduireBordure(c.getOutsideBorder());
            traduireBordure(c.getInsideBorder());
        }
    }

    private static void traduireOnglets(JTabbedPane onglets) {
        for (int i = 0; i < onglets.getTabCount(); i++) {
            onglets.setTitleAt(i, Traducteur.t(onglets.getTitleAt(i)));
            onglets.setToolTipTextAt(i, Traducteur.t(onglets.getToolTipTextAt(i)));
        }
    }

    // ----- Tableaux et listes : les valeurs affichées passent par le Traducteur

    private static void envelopper(JTable table) {
        envelopperRendus(table);
        // un écran peut changer ses renderers après avoir ajouté le tableau : on les reprend quand il s'affiche
        table.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && table.isShowing()
                    && Traducteur.langue() != Langue.FRANCAIS) {
                envelopperRendus(table);
            }
        });
        table.getColumnModel().addColumnModelListener(new TableColumnModelListener() {
            @Override
            public void columnAdded(TableColumnModelEvent e) {
                envelopper(table.getColumnModel().getColumn(e.getToIndex()));
            }

            @Override
            public void columnRemoved(TableColumnModelEvent e) {
                // rien à faire
            }

            @Override
            public void columnMoved(TableColumnModelEvent e) {
                // rien à faire
            }

            @Override
            public void columnMarginChanged(javax.swing.event.ChangeEvent e) {
                // rien à faire
            }

            @Override
            public void columnSelectionChanged(javax.swing.event.ListSelectionEvent e) {
                // rien à faire
            }
        });
    }

    private static void envelopperRendus(JTable table) {
        table.getTableHeader().setDefaultRenderer(RenduTableau.de(table.getTableHeader().getDefaultRenderer()));
        table.setDefaultRenderer(Object.class, RenduTableau.de(table.getDefaultRenderer(Object.class)));
        table.setDefaultRenderer(String.class, RenduTableau.de(table.getDefaultRenderer(String.class)));
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            envelopper(table.getColumnModel().getColumn(i));
        }
    }

    private static void envelopper(TableColumn colonne) {
        if (colonne.getCellRenderer() != null) {
            colonne.setCellRenderer(RenduTableau.de(colonne.getCellRenderer()));
        }
        if (colonne.getHeaderRenderer() != null) {
            colonne.setHeaderRenderer(RenduTableau.de(colonne.getHeaderRenderer()));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void envelopper(JComboBox liste) {
        if (!(liste.getRenderer() instanceof RenduListe)) {
            liste.setRenderer(new RenduListe(liste.getRenderer()));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void envelopper(JList liste) {
        if (!(liste.getCellRenderer() instanceof RenduListe)) {
            liste.setCellRenderer(new RenduListe(liste.getCellRenderer()));
        }
    }

    /** Renderer d'origine d'une colonne, sans l'enveloppe de traduction. */
    public static TableCellRenderer origine(TableCellRenderer rendu) {
        return rendu instanceof RenduTableau r ? r.origine() : rendu;
    }

    /** Renderer de tableau qui traduit le texte produit par le renderer d'origine. */
    private record RenduTableau(TableCellRenderer origine) implements TableCellRenderer {
        static TableCellRenderer de(TableCellRenderer r) {
            return r == null || r instanceof RenduTableau ? r : new RenduTableau(r);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi, boolean focus,
                                                       int ligne, int colonne) {
            Component c = origine.getTableCellRendererComponent(t, valeur, choisi, focus, ligne, colonne);
            if (c instanceof JLabel l) {
                l.setText(Traducteur.t(l.getText()));
                l.setToolTipText(Traducteur.t(l.getToolTipText()));
                if (Traducteur.langue().droiteAGauche()) {
                    l.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                }
            }
            return c;
        }
    }

    /** Renderer de liste (et de liste déroulante) qui traduit le libellé affiché. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private record RenduListe(ListCellRenderer origine) implements ListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList liste, Object valeur, int index, boolean choisi,
                                                      boolean focus) {
            Component c = origine.getListCellRendererComponent(liste, valeur, index, choisi, focus);
            if (c instanceof JLabel l) {
                l.setText(Traducteur.t(l.getText()));
                if (Traducteur.langue().droiteAGauche()) {
                    l.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                }
            }
            return c;
        }
    }

    // ----- Arabe : de droite à gauche

    /** Met le composant et ses enfants de droite à gauche, sauf les composants à sens fixe. */
    private static void orienter(Component racine) {
        racine.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        retablirSensFixe(racine);
        miroir(racine);
    }

    private static void retablirSensFixe(Component c) {
        if (c instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty(SENS_FIXE))) {
            c.applyComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
            return;
        }
        if (c instanceof Container conteneur) {
            for (Component enfant : conteneur.getComponents()) {
                retablirSensFixe(enfant);
            }
        }
    }

    /** BorderLayout : échange les zones gauche et droite (WEST et EAST sont fixes, contrairement à LINE_START). */
    private static void miroir(Component c) {
        if (!(c instanceof Container conteneur)) {
            return;
        }
        if (conteneur instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty(SENS_FIXE))) {
            return;
        }
        if (conteneur.getLayout() instanceof BorderLayout bl
                && !(conteneur instanceof JComponent j && Boolean.TRUE.equals(j.getClientProperty(MIROIR)))) {
            Component ouest = bl.getLayoutComponent(BorderLayout.WEST);
            Component est = bl.getLayoutComponent(BorderLayout.EAST);
            if (ouest != null) {
                bl.removeLayoutComponent(ouest);
            }
            if (est != null) {
                bl.removeLayoutComponent(est);
            }
            if (ouest != null) {
                bl.addLayoutComponent(ouest, BorderLayout.EAST);
            }
            if (est != null) {
                bl.addLayoutComponent(est, BorderLayout.WEST);
            }
            if (conteneur instanceof JComponent j) {
                j.putClientProperty(MIROIR, Boolean.TRUE);
            }
        }
        for (Component enfant : conteneur.getComponents()) {
            miroir(enfant);
        }
    }

    /** Composant ajouté plus tard dans un conteneur déjà mis en miroir : on place aussi ce composant en miroir. */
    private static void miroirAjout(Container parent, Component enfant) {
        if (parent.getLayout() instanceof BorderLayout bl && parent instanceof JComponent j
                && Boolean.TRUE.equals(j.getClientProperty(MIROIR))) {
            Object position = bl.getConstraints(enfant);
            if (BorderLayout.WEST.equals(position) || BorderLayout.EAST.equals(position)) {
                bl.removeLayoutComponent(enfant);
                bl.addLayoutComponent(enfant, BorderLayout.WEST.equals(position) ? BorderLayout.EAST : BorderLayout.WEST);
            }
        }
    }
}
