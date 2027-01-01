package ma.emsi.cabinet.view.utilisateur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.view.MainFrame;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.langue.ChoixLangue;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.theme.BordureArrondie;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.DentalTheme;

/**
 * Fenêtre de connexion : photo du cabinet à gauche, formulaire à droite.
 * Elle ne parle qu'au LoginController, fourni par l'ApplicationContext.
 */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Photo de la moitié gauche (sans texte : les textes sont dessinés par le code, donc traduits). */
    private static final String PHOTO = "/assets/images/auth/cabinet-connexion.jpg";
    /** Part de la largeur occupée par la photo. */
    private static final double PART_PHOTO = 0.41;
    /** Largeur maximale de la colonne du formulaire. */
    private static final int LARGEUR_FORMULAIRE = 440;

    private static final Color COULEUR_BOUTON = new Color(0x0B625C);
    private static final Color COULEUR_SOUS_TITRE = new Color(0x4B5563);
    private static final Color COULEUR_OEIL = new Color(0x4B5563);

    private final transient ApplicationContext contexte;
    private final transient LoginController controller;
    private final boolean droiteAGauche = Traducteur.langue().droiteAGauche();
    private final JTextField champLogin = new JTextField(20);
    private final JPasswordField champMotDePasse = new JPasswordField(20);
    private final char masque = champMotDePasse.getEchoChar();
    private final JLabel message = Ui.message();
    private final JButton boutonConnexion = Ui.bouton("Se connecter");
    private final JButton boutonOeil = new JButton();
    private boolean motDePasseVisible;

    public LoginFrame(ApplicationContext contexte) {
        super("DentalSoft – Connexion");
        this.contexte = contexte;
        this.controller = contexte.getBean(LoginController.class);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setContentPane(construire());
        getRootPane().setDefaultButton(boutonConnexion);     // touche Entrée = Se connecter
        boutonConnexion.addActionListener(e -> seConnecter());
        setMinimumSize(new Dimension(900, 600));
        setSize(tailleDeDepart());
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                champLogin.requestFocusInWindow();          // on tape l'identifiant tout de suite
            }
        });
    }

    /** 1040 x 660, réduit si l'écran est plus petit (portable à 150 %, par exemple). */
    private static Dimension tailleDeDepart() {
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        return new Dimension(Math.min(1040, ecran.width - 40), Math.min(660, ecran.height - 40));
    }

    private JPanel construire() {
        JPanel fond = new JPanel(new Partage());
        fond.add(new PanneauPhoto());
        fond.add(construireCoteFormulaire());
        return fond;
    }

    /** Moitié droite : sélecteur de langue en haut, formulaire centré. */
    private JPanel construireCoteFormulaire() {
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setBackground(Charte.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;

        ChoixLangue langue = new ChoixLangue(this::rouvrirDansLaLangue);
        int hauteurLangue = langue.getPreferredSize().height + 18;
        g.gridy = 0;
        g.anchor = GridBagConstraints.FIRST_LINE_END;
        g.insets = new Insets(18, 18, 0, 18);
        droite.add(langue, g);

        g.gridy = 1;
        g.weightx = 1;
        g.weighty = 1;
        g.anchor = GridBagConstraints.CENTER;
        g.insets = new Insets(0, 40, 0, 40);
        droite.add(construireFormulaire(), g);

        g.gridy = 2;                                   // même hauteur que la langue : le formulaire reste centré
        g.weighty = 0;
        g.insets = new Insets(0, 0, 0, 0);
        droite.add(Box.createVerticalStrut(hauteurLangue), g);
        return droite;
    }

    private JPanel construireFormulaire() {
        JPanel colonne = new JPanel(new GridBagLayout());
        colonne.setOpaque(false);
        colonne.setPreferredSize(new Dimension(LARGEUR_FORMULAIRE, 430));
        colonne.setMinimumSize(new Dimension(320, 430));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel titre = texte("Connexion", Font.BOLD, 42, Charte.TEXTE);
        titre.setHorizontalAlignment(SwingConstants.CENTER);
        colonne.add(titre, g);

        JLabel sousTitre = texte("Accédez à votre espace de travail.", Font.PLAIN, 18, COULEUR_SOUS_TITRE);
        sousTitre.setHorizontalAlignment(SwingConstants.CENTER);
        g.insets = new Insets(2, 0, 34, 0);
        colonne.add(sousTitre, g);

        g.insets = new Insets(0, 0, 8, 0);
        colonne.add(etiquette("Identifiant"), g);
        preparerChamp(champLogin, "Votre identifiant", 0);
        g.insets = new Insets(0, 0, 20, 0);
        colonne.add(champLogin, g);

        g.insets = new Insets(0, 0, 8, 0);
        colonne.add(etiquette("Mot de passe"), g);
        preparerChamp(champMotDePasse, "Votre mot de passe", 38);
        ajouterOeil();
        g.insets = new Insets(0, 0, 0, 0);
        colonne.add(champMotDePasse, g);

        message.setFont(Charte.police(Font.PLAIN, 13));
        message.setPreferredSize(new Dimension(0, 20));
        g.insets = new Insets(10, 2, 10, 0);
        colonne.add(message, g);

        boutonConnexion.setBackground(COULEUR_BOUTON);
        boutonConnexion.setFont(Charte.police(Font.BOLD, 18));
        boutonConnexion.setPreferredSize(new Dimension(0, 48));
        boutonConnexion.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        g.insets = new Insets(0, 0, 30, 0);
        colonne.add(boutonConnexion, g);

        JLabel pied = texte("Accès réservé au personnel autorisé.", Font.PLAIN, 14, Charte.TEXTE_DOUX);
        pied.setHorizontalAlignment(SwingConstants.CENTER);
        g.insets = new Insets(0, 0, 0, 0);
        colonne.add(pied, g);
        return colonne;
    }

    /** Champ sans icône, texte à 19 px du bord ; {@code placeOeil} réserve la place du bouton « œil ». */
    private void preparerChamp(JTextField champ, String indication, int placeOeil) {
        champ.putClientProperty(ChampUI.INDICATION, indication);
        champ.setFont(Charte.police(Font.PLAIN, 15));
        champ.setPreferredSize(new Dimension(0, 44));
        int gauche = droiteAGauche ? 19 + placeOeil : 19;
        int droite = droiteAGauche ? 19 : 19 + placeOeil;
        champ.setBorder(new BordureArrondie(Charte.ARRONDI_CHAMP, new Insets(8, gauche, 8, droite), true));
        champ.getAccessibleContext().setAccessibleName(Traducteur.t(indication));
    }

    /** Bouton « œil » dans le champ mot de passe : affiche ou masque ce qui est tapé. */
    private void ajouterOeil() {
        boutonOeil.putClientProperty(BoutonUI.VARIANTE, BoutonUI.NU);
        boutonOeil.setIcon(new IconeOeil());
        boutonOeil.setFocusable(false);
        boutonOeil.setBorder(null);
        boutonOeil.setContentAreaFilled(false);
        boutonOeil.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boutonOeil.setToolTipText("Afficher le mot de passe");
        boutonOeil.addActionListener(e -> basculerMotDePasse());
        champMotDePasse.setLayout(new PlaceOeil());
        champMotDePasse.add(boutonOeil);
    }

    private void basculerMotDePasse() {
        motDePasseVisible = !motDePasseVisible;
        champMotDePasse.setEchoChar(motDePasseVisible ? (char) 0 : masque);
        boutonOeil.setToolTipText(motDePasseVisible ? "Masquer le mot de passe" : "Afficher le mot de passe");
        boutonOeil.repaint();
        champMotDePasse.requestFocusInWindow();
    }

    /** Nouvelle langue : l'écran de connexion est reconstruit (textes, police, sens d'écriture). */
    private void rouvrirDansLaLangue() {
        DentalTheme.reinstaller();
        LoginFrame nouvelle = new LoginFrame(contexte);
        nouvelle.setBounds(getBounds());
        nouvelle.setExtendedState(getExtendedState());
        nouvelle.setVisible(true);
        dispose();
    }

    private static JLabel texte(String texte, int style, float taille, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(style, taille));
        l.setForeground(couleur);
        return l;
    }

    private static JLabel etiquette(String texte) {
        return texte(texte, Font.BOLD, 16, Charte.TEXTE);
    }

    private void seConnecter() {
        String login = champLogin.getText();
        char[] motDePasse = champMotDePasse.getPassword();
        Ui.executer(boutonConnexion, message, () -> controller.connecter(login, motDePasse), utilisateur -> {
            Arrays.fill(motDePasse, '\0');                  // efface le mot de passe de la mémoire
            new MainFrame(contexte).setVisible(true);
            dispose();
        });
        champMotDePasse.setText("");
        if (motDePasseVisible) {
            basculerMotDePasse();                           // champ vidé : on remasque la saisie
        }
    }

    /** Photo à gauche (à droite en arabe), formulaire sur le reste de la largeur. */
    private static final class Partage implements LayoutManager {

        @Override
        public void layoutContainer(Container parent) {
            Component photo = parent.getComponent(0);
            Component formulaire = parent.getComponent(1);
            int w = parent.getWidth();
            int h = parent.getHeight();
            int largeurPhoto = (int) Math.round(w * PART_PHOTO);
            if (parent.getComponentOrientation().isLeftToRight()) {
                photo.setBounds(0, 0, largeurPhoto, h);
                formulaire.setBounds(largeurPhoto, 0, w - largeurPhoto, h);
            } else {
                formulaire.setBounds(0, 0, w - largeurPhoto, h);
                photo.setBounds(w - largeurPhoto, 0, largeurPhoto, h);
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return new Dimension(1024, 620);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(880, 560);
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
            // les deux composants sont pris dans l'ordre d'ajout
        }

        @Override
        public void removeLayoutComponent(Component comp) {
            // rien à mémoriser
        }
    }

    /** Place le bouton « œil » au bord du champ mot de passe, hors de la zone de saisie. */
    private final class PlaceOeil implements LayoutManager {

        @Override
        public void layoutContainer(Container champ) {
            int taille = 34;
            int x = droiteAGauche ? 6 : champ.getWidth() - taille - 6;
            boutonOeil.setBounds(x, (champ.getHeight() - taille) / 2, taille, taille);
        }

        @Override
        public Dimension preferredLayoutSize(Container champ) {
            return champ.getSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container champ) {
            return new Dimension(0, 0);
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
            // un seul composant : le bouton « œil »
        }

        @Override
        public void removeLayoutComponent(Component comp) {
            // rien à mémoriser
        }
    }

    /** Œil ouvert (mot de passe masqué) ou barré (mot de passe visible), dessiné en vectoriel. */
    private final class IconeOeil implements Icon {

        private static final int TAILLE = 20;

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.scale(TAILLE / 24.0, TAILLE / 24.0);
            g2.setColor(COULEUR_OEIL);
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D oeil = new Path2D.Double();
            oeil.moveTo(2, 12);
            oeil.curveTo(4.5, 6.8, 8, 5, 12, 5);
            oeil.curveTo(16, 5, 19.5, 6.8, 22, 12);
            oeil.curveTo(19.5, 17.2, 16, 19, 12, 19);
            oeil.curveTo(8, 19, 4.5, 17.2, 2, 12);
            oeil.closePath();
            g2.draw(oeil);
            g2.drawOval(9, 9, 6, 6);
            if (motDePasseVisible) {
                g2.drawLine(3, 3, 21, 21);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return TAILLE;
        }

        @Override
        public int getIconHeight() {
            return TAILLE;
        }
    }

    /** Moitié photo : image du cabinet, logo, accroche et pied de page dessinés par-dessus. */
    private static final class PanneauPhoto extends JComponent {

        private static final long serialVersionUID = 1L;
        private static final BufferedImage IMAGE = chargerPhoto();
        private static final int MARGE = 36;

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int w = getWidth();
            int h = getHeight();
            peindreFond(g2, w, h);

            // voiles sombres en haut et en bas : le texte blanc reste lisible
            g2.setPaint(new GradientPaint(0, 0, new Color(4, 38, 36, 110), 0, h * 0.22f, new Color(4, 38, 36, 0)));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new GradientPaint(0, h * 0.52f, new Color(4, 34, 32, 0), 0, h, new Color(4, 34, 32, 150)));
            g2.fillRect(0, 0, w, h);

            boolean ltr = getComponentOrientation().isLeftToRight();
            peindreMarque(g2, w, ltr);
            peindreAccroche(g2, w, h, ltr);

            g2.setFont(Charte.police(Font.PLAIN, 13));
            g2.setColor(new Color(255, 255, 255, 225));
            String pied = "DentalSoft · EMSI";
            g2.drawString(pied, ltr ? 28 : w - 28 - g2.getFontMetrics().stringWidth(pied), h - 26);
            g2.dispose();
        }

        /** L'image couvre tout le panneau (recadrée au centre), sinon le dégradé de la marque. */
        private void peindreFond(Graphics2D g2, int w, int h) {
            if (IMAGE == null) {
                g2.setPaint(new GradientPaint(0, 0, Charte.DEGRADE_DEBUT, w, h, Charte.DEGRADE_FIN));
                g2.fillRect(0, 0, w, h);
                return;
            }
            double echelle = Math.max((double) w / IMAGE.getWidth(), (double) h / IMAGE.getHeight());
            int iw = (int) Math.ceil(IMAGE.getWidth() * echelle);
            int ih = (int) Math.ceil(IMAGE.getHeight() * echelle);
            g2.drawImage(IMAGE, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
        }

        /** Carré arrondi avec la dent, puis « DentalSoft ». */
        private void peindreMarque(Graphics2D g2, int w, boolean ltr) {
            int cote = 50;
            int x = ltr ? MARGE : w - MARGE - cote;
            int y = 34;
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(x + 1, y + 1, cote - 2, cote - 2, 22, 22));
            peindreDent(g2, x + 11, y + 11, 28);

            g2.setFont(Charte.police(Font.BOLD, 28));
            FontMetrics fm = g2.getFontMetrics();
            String nom = "DentalSoft";
            int tx = ltr ? x + cote + 14 : x - 14 - fm.stringWidth(nom);
            g2.drawString(nom, tx, y + (cote - fm.getHeight()) / 2 + fm.getAscent());
        }

        /** Dent au trait (même dessin que les icônes de l'application : grille de 24). */
        private static void peindreDent(Graphics2D g, int x, int y, int taille) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.scale(taille / 24.0, taille / 24.0);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D dent = new Path2D.Double();
            dent.moveTo(12, 5.5);
            dent.curveTo(10.5, 4.5, 9, 3, 7, 3);
            dent.curveTo(4.5, 3, 3, 5, 3, 7.5);
            dent.curveTo(3, 9.5, 3.5, 11, 4, 12.5);
            dent.curveTo(4.5, 14, 5, 16.5, 5.5, 19);
            dent.curveTo(6, 21, 6.5, 22, 7.5, 22);
            dent.curveTo(9, 22, 9.5, 17.5, 12, 17.5);
            dent.curveTo(14.5, 17.5, 15, 22, 16.5, 22);
            dent.curveTo(17.5, 22, 18, 21, 18.5, 19);
            dent.curveTo(19, 16.5, 19.5, 14, 20, 12.5);
            dent.curveTo(20.5, 11, 21, 9.5, 21, 7.5);
            dent.curveTo(21, 5, 19.5, 3, 17, 3);
            dent.curveTo(15, 3, 13.5, 4.5, 12, 5.5);
            dent.closePath();
            g2.draw(dent);
            Path2D reflet = new Path2D.Double();
            reflet.moveTo(6.3, 8.6);
            reflet.quadTo(6.4, 6.3, 8.6, 6.1);
            g2.draw(reflet);
            g2.dispose();
        }

        /** Deux lignes en bas ; la taille baisse si une traduction est plus longue que la largeur. */
        private void peindreAccroche(Graphics2D g2, int w, int h, boolean ltr) {
            String[] lignes = {Traducteur.t("Votre cabinet."), Traducteur.t("En toute simplicité.")};
            int disponible = w - 2 * MARGE;
            float taille = 32;
            FontMetrics fm;
            do {
                g2.setFont(Charte.police(Font.BOLD, taille));
                fm = g2.getFontMetrics();
                taille -= 1;
            } while (taille > 18 && Math.max(fm.stringWidth(lignes[0]), fm.stringWidth(lignes[1])) > disponible);
            g2.setColor(Color.WHITE);
            int interligne = Math.round(fm.getAscent() * 1.15f);
            int base = h - 96 - interligne;
            for (String ligne : lignes) {
                g2.drawString(ligne, ltr ? MARGE - 2 : w - MARGE + 2 - fm.stringWidth(ligne), base);
                base += interligne;
            }
        }

        private static BufferedImage chargerPhoto() {
            try (InputStream in = LoginFrame.class.getResourceAsStream(PHOTO)) {
                return in == null ? null : ImageIO.read(in);
            } catch (IOException e) {
                return null;                               // le dégradé de la marque remplace la photo
            }
        }
    }
}
