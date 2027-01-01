package ma.emsi.cabinet.view.notification;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;

import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;

/**
 * Annonces qui glissent en haut de la fenêtre quand une notification arrive, sans bloquer le travail en cours.
 * Elles se ferment seules ; la notification reste dans la cloche.
 */
final class AnnoncesEcran {

    private static final int LARGEUR = 372;
    private static final int HAUTEUR = 124;
    private static final int ECART = 10;
    private static final int HAUT = 84;                         // sous la barre du haut
    private static final int BORD = 24;
    private static final int DUREE_MS = 9_000;
    private static final int MAX = 3;

    private final JFrame fenetre;
    private final Consumer<NotificationDto> ouvrir;
    private final List<Carte> cartes = new ArrayList<>();
    private final Timer animation = new Timer(15, e -> avancer());

    AnnoncesEcran(JFrame fenetre, Consumer<NotificationDto> ouvrir) {
        this.fenetre = fenetre;
        this.ouvrir = ouvrir;
        fenetre.getLayeredPane().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                animation.start();
            }
        });
    }

    void afficher(NotificationDto notification) {
        if (cartes.size() >= MAX) {
            retirer(cartes.get(0));
        }
        Carte carte = new Carte(notification);
        carte.setSize(LARGEUR, HAUTEUR);
        carte.applyComponentOrientation(fenetre.getComponentOrientation());
        carte.setLocation(horsEcran(), HAUT + cartes.size() * (HAUTEUR + ECART));
        carte.doLayout();
        cartes.add(carte);
        fenetre.getLayeredPane().add(carte, JLayeredPane.POPUP_LAYER);
        carte.validate();
        animation.start();
        Timer fin = new Timer(DUREE_MS, e -> retirer(carte));
        fin.setRepeats(false);
        fin.start();
    }

    void fermer() {
        animation.stop();
        List.copyOf(cartes).forEach(this::retirer);
    }

    private void retirer(Carte carte) {
        if (cartes.remove(carte)) {
            JLayeredPane p = fenetre.getLayeredPane();
            p.remove(carte);
            p.repaint(carte.getBounds());
            animation.start();                                   // les suivantes remontent
        }
    }

    private boolean versLaGauche() {
        return fenetre.getComponentOrientation().isLeftToRight();
    }

    private int horsEcran() {
        return versLaGauche() ? fenetre.getLayeredPane().getWidth() : -LARGEUR;
    }

    private int cibleX() {
        return versLaGauche() ? fenetre.getLayeredPane().getWidth() - LARGEUR - BORD : BORD;
    }

    /** Rapproche chaque carte de sa place, de moins en moins vite. */
    private void avancer() {
        boolean bouge = false;
        for (int i = 0; i < cartes.size(); i++) {
            Carte c = cartes.get(i);
            int x = pas(c.getX(), cibleX());
            int y = pas(c.getY(), HAUT + i * (HAUTEUR + ECART));
            if (x != c.getX() || y != c.getY()) {
                c.setLocation(x, y);
                bouge = true;
            }
        }
        if (!bouge) {
            animation.stop();
        }
    }

    private static int pas(int position, int cible) {
        int reste = cible - position;
        int pas = reste / 5;
        return pas == 0 ? cible : position + pas;
    }

    private final class Carte extends JPanel {

        private static final long serialVersionUID = 1L;
        private final Color accent;

        Carte(NotificationDto n) {
            super(new BorderLayout(12, 0));
            accent = StyleNotification.couleur(n.type());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 12));
            JPanel gauche = new JPanel(new BorderLayout());
            gauche.setOpaque(false);
            gauche.add(new JLabel(StyleNotification.icone(n.type(), 40)), BorderLayout.NORTH);
            add(gauche, BorderLayout.LINE_START);

            JPanel centre = new JPanel(new BorderLayout(0, 3));
            centre.setOpaque(false);
            JLabel titre = new JLabel(n.titre());
            titre.setFont(Charte.gras(14));
            titre.setForeground(Charte.TEXTE);
            centre.add(titre, BorderLayout.NORTH);
            JTextArea texte = new JTextArea(Traducteur.t(n.message()));
            texte.setEditable(false);
            texte.setFocusable(false);
            texte.setLineWrap(true);
            texte.setWrapStyleWord(true);
            texte.setOpaque(false);
            texte.setBorder(null);
            texte.setFont(Charte.police(java.awt.Font.PLAIN, 13));
            texte.setForeground(Charte.TEXTE_MOYEN);
            centre.add(texte, BorderLayout.CENTER);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
            actions.setOpaque(false);
            JButton voir = lien("Ouvrir");
            voir.addActionListener(e -> {
                retirer(this);
                ouvrir.accept(n);
            });
            actions.add(voir);
            centre.add(actions, BorderLayout.SOUTH);
            add(centre, BorderLayout.CENTER);

            JPanel droite = new JPanel(new BorderLayout());
            droite.setOpaque(false);
            JButton fermer = new JButton(Theme.symbol(Symbol.CANCEL_ACTION, 14, Charte.TEXTE_DOUX));
            fermer.putClientProperty(BoutonUI.VARIANTE, BoutonUI.NU);
            fermer.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
            fermer.setToolTipText("Fermer");
            fermer.setFocusable(false);
            fermer.addActionListener(e -> retirer(this));
            droite.add(fermer, BorderLayout.NORTH);
            add(droite, BorderLayout.LINE_END);
        }

        private JButton lien(String texte) {
            JButton b = new JButton(texte);
            b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.NU);
            b.setForeground(Charte.PRIMAIRE);
            b.setFont(Charte.gras(13));
            b.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
            b.setFocusable(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return b;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(LARGEUR, HAUTEUR);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            for (int i = 5; i > 0; i--) {                       // ombre douce
                g2.setColor(Charte.alpha(Charte.OMBRE, 7));
                g2.fillRoundRect(5 - i, 6 - i, w - 10 + 2 * i, h - 9 + 2 * i, 22 + i, 22 + i);
            }
            g2.setColor(Charte.SURFACE);
            g2.fillRoundRect(5, 4, w - 10, h - 10, 20, 20);
            g2.setColor(Charte.BORDURE);
            g2.drawRoundRect(5, 4, w - 11, h - 11, 20, 20);
            g2.setColor(accent);
            int x = getComponentOrientation().isLeftToRight() ? 5 : w - 9;
            g2.fillRoundRect(x, 20, 4, h - 42, 4, 4);
            g2.dispose();
        }
    }

    /** Pour les tests d'écran. */
    List<? extends JComponent> cartes() {
        return List.copyOf(cartes);
    }
}
