package ma.emsi.cabinet.view.utilisateur;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.view.DashboardStyle;
import ma.emsi.cabinet.view.MainFrame;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.langue.ChoixLangue;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.DentalTheme;

/** Fenêtre de connexion. Elle ne parle qu'au LoginController, fourni par l'ApplicationContext. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ApplicationContext contexte;
    private final transient LoginController controller;
    private final JTextField champLogin = new JTextField(20);
    private final JPasswordField champMotDePasse = new JPasswordField(20);
    private final JLabel message = Ui.message();
    private final JButton boutonConnexion = Ui.bouton("Se connecter");

    public LoginFrame(ApplicationContext contexte) {
        super("DentalSoft - Connexion");
        this.contexte = contexte;
        this.controller = contexte.getBean(LoginController.class);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setContentPane(construire());
        getRootPane().setDefaultButton(boutonConnexion);     // touche Entrée = Se connecter
        boutonConnexion.addActionListener(e -> seConnecter());
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
    }

    private JPanel construire() {
        JPanel fond = new JPanel(new GridLayout(1, 2));
        fond.add(construirePresentation());

        JPanel droite = new JPanel(new GridBagLayout());
        droite.setBackground(Charte.SURFACE);
        droite.add(construireFormulaire());
        fond.add(droite);
        return fond;
    }

    /** Moitié gauche : dégradé de la marque et quelques mots sur l'application. */
    private JPanel construirePresentation() {
        JPanel panneau = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, Charte.DEGRADE_DEBUT, getWidth(), getHeight(), Charte.DEGRADE_FIN));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Charte.alpha(Color.WHITE, 20));
                g2.fillOval(getWidth() - 260, -120, 380, 380);
                g2.fillOval(-140, getHeight() - 220, 320, 320);
                DashboardStyle.icon("tooth", Charte.alpha(Color.WHITE, 40), 260)
                        .paintIcon(this, g2, getWidth() - 250, getHeight() - 300);
                g2.dispose();
            }
        };
        panneau.setBorder(BorderFactory.createEmptyBorder(44, 48, 44, 48));

        JLabel marque = new JLabel("DentalSoft", new javax.swing.ImageIcon(blanc(44)), JLabel.LEFT);
        marque.setIconTextGap(12);
        marque.setFont(Charte.police(Font.BOLD, 22));
        marque.setForeground(Charte.TEXTE_INVERSE);
        panneau.add(marque, BorderLayout.NORTH);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.anchor = GridBagConstraints.WEST;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 22, 0);
        JLabel accroche = new JLabel("<html>Le cabinet dentaire,<br>simplement organisé.</html>");
        accroche.setFont(Charte.police(Font.BOLD, 30));
        accroche.setForeground(Charte.TEXTE_INVERSE);
        centre.add(accroche, g);
        g.insets = new Insets(0, 0, 12, 0);
        for (String point : new String[] {"Dossiers patients et antécédents", "Consultations et actes",
                "Facturation et suivi des paiements"}) {
            JLabel l = new JLabel(point, Theme.symbol(Symbol.NEXT, 16, Charte.TEXTE_INVERSE), JLabel.LEFT);
            l.setFont(Charte.police(Font.PLAIN, 15));
            l.setForeground(Charte.alpha(Charte.TEXTE_INVERSE, 230));
            l.setIconTextGap(10);
            centre.add(l, g);
        }
        panneau.add(centre, BorderLayout.CENTER);

        JLabel pied = new JLabel("DentalSoft · EMSI");
        pied.setFont(Charte.police(Font.PLAIN, 12));
        pied.setForeground(Charte.alpha(Charte.TEXTE_INVERSE, 190));
        panneau.add(pied, BorderLayout.SOUTH);
        return panneau;
    }

    /** Carré blanc arrondi avec la dent en couleur primaire (logo sur fond foncé). */
    private static java.awt.image.BufferedImage blanc(int taille) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(taille, taille,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, taille, taille, taille / 2, taille / 2);
        DashboardStyle.icon("tooth", Charte.PRIMAIRE, 26).paintIcon(null, g2, (taille - 26) / 2, (taille - 26) / 2);
        g2.dispose();
        return img;
    }

    /** Moitié droite : le formulaire. */
    private JPanel construireFormulaire() {
        JPanel carte = new JPanel(new GridBagLayout());
        carte.setOpaque(false);
        carte.setPreferredSize(new Dimension(360, 420));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 4, 0);

        JPanel ligneLangue = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        ligneLangue.setOpaque(false);
        ligneLangue.add(new ChoixLangue(this::rouvrirDansLaLangue));
        g.insets = new Insets(0, 0, 18, 0);
        carte.add(ligneLangue, g);
        g.insets = new Insets(0, 0, 4, 0);

        JLabel titre = new JLabel("Connexion");
        titre.setFont(Charte.police(Font.BOLD, 26));
        titre.setForeground(Charte.TEXTE);
        carte.add(titre, g);
        JLabel sousTitre = new JLabel("Accédez à votre espace de travail");
        sousTitre.setFont(Charte.police(Font.PLAIN, 14));
        sousTitre.setForeground(Charte.TEXTE_DOUX);
        g.insets = new Insets(0, 0, 26, 0);
        carte.add(sousTitre, g);

        g.insets = new Insets(0, 0, 6, 0);
        carte.add(etiquette("Identifiant"), g);
        champLogin.putClientProperty(ChampUI.INDICATION, "Votre login");
        champLogin.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.PATIENT, 17, Charte.TEXTE_DOUX));
        champLogin.setPreferredSize(new Dimension(0, 42));
        g.insets = new Insets(0, 0, 16, 0);
        carte.add(champLogin, g);

        g.insets = new Insets(0, 0, 6, 0);
        carte.add(etiquette("Mot de passe"), g);
        champMotDePasse.putClientProperty(ChampUI.INDICATION, "••••••••");
        champMotDePasse.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.PASSWORD, 17, Charte.TEXTE_DOUX));
        champMotDePasse.setPreferredSize(new Dimension(0, 42));
        g.insets = new Insets(0, 0, 8, 0);
        carte.add(champMotDePasse, g);

        g.insets = new Insets(0, 0, 8, 0);
        carte.add(message, g);
        boutonConnexion.setFont(Charte.police(Font.BOLD, 14));
        boutonConnexion.setIcon(Theme.symbol(Symbol.LOGIN, 17, Charte.TEXTE_INVERSE));
        boutonConnexion.setPreferredSize(new Dimension(0, 44));
        g.insets = new Insets(6, 0, 0, 0);
        carte.add(boutonConnexion, g);
        return carte;
    }

    /** Nouvelle langue : l'écran de connexion est reconstruit (textes, police, sens d'écriture). */
    private void rouvrirDansLaLangue() {
        DentalTheme.reinstaller();
        LoginFrame nouvelle = new LoginFrame(contexte);
        nouvelle.setBounds(getBounds());
        nouvelle.setVisible(true);
        dispose();
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        return l;
    }

    private void seConnecter() {
        String login = champLogin.getText();
        char[] motDePasse = champMotDePasse.getPassword();
        Ui.executer(boutonConnexion, message, () -> controller.connecter(login, motDePasse), utilisateur -> {
            java.util.Arrays.fill(motDePasse, '\0');           // efface le mot de passe de la mémoire
            new MainFrame(contexte).setVisible(true);
            dispose();
        });
        champMotDePasse.setText("");
    }
}
