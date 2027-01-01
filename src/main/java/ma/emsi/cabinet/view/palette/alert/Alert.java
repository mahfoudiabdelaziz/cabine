package ma.emsi.cabinet.view.palette.alert;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.Pictos;

/**
 * Boîtes de message du module Patients (DentalPro), aux couleurs de DentalSoft : une icône, un titre, le texte
 * et les boutons. La hauteur suit le texte ; un texte très long défile.
 */
public final class Alert {

    private static final int LARGEUR_TEXTE = 380;
    private static final int HAUTEUR_MAX = 240;

    private enum Genre {
        INFO("Information", Theme.Symbol.CHECK, Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX),
        SUCCES("Succès", Theme.Symbol.CHECK, Charte.VERT, Charte.VERT_DOUX),
        ATTENTION("Attention", Theme.Symbol.EMERGENCY, Charte.ORANGE, Charte.ORANGE_DOUX),
        ERREUR("Erreur", Theme.Symbol.CANCEL_CIRCLE, Charte.ROUGE, Charte.ROUGE_DOUX),
        CONFIRMATION("Confirmation", Theme.Symbol.ABOUT, Charte.BLEU, Charte.BLEU_DOUX);

        private final String titre;
        private final Theme.Symbol symbole;
        private final Color couleur;
        private final Color fond;

        Genre(String titre, Theme.Symbol symbole, Color couleur, Color fond) {
            this.titre = titre;
            this.symbole = symbole;
            this.couleur = couleur;
            this.fond = fond;
        }
    }

    private Alert() {
    }

    public static void info(Component parent, String message) {
        show(parent, Genre.INFO, message);
    }

    public static void success(Component parent, String message) {
        show(parent, Genre.SUCCES, message);
    }

    public static void warning(Component parent, String message) {
        show(parent, Genre.ATTENTION, message);
    }

    public static void error(Component parent, String message) {
        show(parent, Genre.ERREUR, message);
    }

    public static boolean confirm(Component parent, String message) {
        return show(parent, Genre.CONFIRMATION, message);
    }

    private static boolean show(Component parent, Genre genre, String message) {
        boolean[] resultat = {false};
        Window fenetre = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialogue = new JDialog(fenetre, Dialog.ModalityType.APPLICATION_MODAL);
        dialogue.setUndecorated(true);

        JPanel contenu = new JPanel(new BorderLayout(16, 18));
        contenu.setBackground(Charte.SURFACE);
        contenu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Charte.BORDURE_CHAMP), new EmptyBorder(22, 22, 18, 22)));
        JLabel icone = new JLabel(Pictos.badge(Theme.symbol(genre.symbole, 24, genre.couleur), genre.fond, 46));
        icone.setVerticalAlignment(SwingConstants.TOP);
        contenu.add(icone, BorderLayout.LINE_START);

        JPanel textes = new JPanel(new BorderLayout(0, 6));
        textes.setOpaque(false);
        JLabel titre = new JLabel(genre.titre);
        titre.setFont(Charte.gras(17));
        textes.add(titre, BorderLayout.NORTH);
        textes.add(zoneTexte(Traducteur.t(message)), BorderLayout.CENTER);
        contenu.add(textes, BorderLayout.CENTER);

        JButton oui = bouton(genre == Genre.CONFIRMATION ? "Oui" : "OK", true);
        oui.addActionListener(e -> {
            resultat[0] = true;
            dialogue.dispose();
        });
        JButton non = bouton("Non", false);
        non.addActionListener(e -> dialogue.dispose());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        boutons.setOpaque(false);
        if (genre == Genre.CONFIRMATION) {
            boutons.add(non);
        }
        boutons.add(oui);
        contenu.add(boutons, BorderLayout.SOUTH);

        raccourcis(dialogue, oui);
        deplacable(dialogue, contenu);
        dialogue.setContentPane(contenu);
        dialogue.pack();
        dialogue.setLocationRelativeTo(fenetre);
        dialogue.setVisible(true);
        return resultat[0];
    }

    /** Texte renvoyé à la ligne, à sa hauteur exacte ; au-delà de la limite, il défile. */
    private static JComponent zoneTexte(String message) {
        JTextArea zone = new JTextArea(message);
        zone.setFont(Charte.police(Font.PLAIN, 14));
        zone.setForeground(Charte.TEXTE_MOYEN);
        zone.setEditable(false);
        zone.setFocusable(false);
        zone.setLineWrap(true);
        zone.setWrapStyleWord(true);
        zone.setOpaque(false);
        zone.setBorder(new EmptyBorder(0, 0, 0, 0));
        zone.setSize(LARGEUR_TEXTE, Short.MAX_VALUE);                 // largeur fixée : la hauteur se calcule
        int hauteur = zone.getPreferredSize().height + 2;
        JScrollPane defilement = new JScrollPane(zone, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.setPreferredSize(new Dimension(LARGEUR_TEXTE, Math.min(hauteur, HAUTEUR_MAX)));
        return defilement;
    }

    private static JButton bouton(String texte, boolean principal) {
        JButton b = Theme.actionButton(texte, principal ? Theme.Symbol.CHECK : Theme.Symbol.CANCEL_ACTION, principal);
        b.setPreferredSize(new Dimension(104, 38));
        return b;
    }

    /** Entrée valide, Échap ferme (équivaut à « Non »). */
    private static void raccourcis(JDialog dialogue, JButton oui) {
        JRootPane racine = dialogue.getRootPane();
        InputMap touches = racine.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actions = racine.getActionMap();
        touches.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "valider");
        actions.put("valider", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                oui.doClick();
            }
        });
        touches.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fermer");
        actions.put("fermer", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dialogue.dispose();
            }
        });
    }

    /** La boîte n'a pas de barre de titre : on la déplace en tirant son fond. */
    private static void deplacable(JDialog dialogue, JComponent poignee) {
        Point[] depart = {null};
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                depart[0] = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (depart[0] != null) {
                    Point p = e.getLocationOnScreen();
                    dialogue.setLocation(p.x - depart[0].x, p.y - depart[0].y);
                }
            }
        };
        poignee.addMouseListener(souris);
        poignee.addMouseMotionListener(souris);
    }
}
