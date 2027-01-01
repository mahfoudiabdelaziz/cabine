package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.font.TextAttribute;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.controller.DashboardController;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.controller.certificat.CertificatController;
import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.controller.rappel.RappelController;
import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.controller.utilisateur.UtilisateurController;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.view.agenda.AgendaPanel;
import ma.emsi.cabinet.view.agenda.SalleAttentePanel;
import ma.emsi.cabinet.view.certificat.CertificatPanel;
import ma.emsi.cabinet.view.consultation.ConsultationPanel;
import ma.emsi.cabinet.controller.ordonnance.OrdonnanceController;
import ma.emsi.cabinet.view.ordonnance.OrdonnancePanel;
import ma.emsi.cabinet.view.facturation.FacturationPanel;
import ma.emsi.cabinet.view.langue.ChoixLangue;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.patient.PatientWorkspacePanel;
import ma.emsi.cabinet.view.rappel.RappelPanel;
import ma.emsi.cabinet.view.stock.StockPanel;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.DentalTheme;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.view.theme.Pictos;
import ma.emsi.cabinet.view.utilisateur.LoginFrame;
import ma.emsi.cabinet.view.utilisateur.UtilisateurPanel;


/**
 * Fenêtre principale : menu latéral selon le rôle, barre du haut, et zone centrale où s'affiche
 * l'écran du module choisi. Elle rassemble les écrans de tous les modules intégrés.
 *
 * <p>Pour ajouter l'écran d'un module, l'intégrateur ajoute un bloc dans {@link #enregistrerModules()}.
 * L'icône du menu se choisit dans {@link #iconeDuModule(String)}.</p>
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String SALLE = "Salle d’attente";
    private static final DateTimeFormatter JOUR =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy");                 // + langue choisie (voir barre du haut)

    private final transient ApplicationContext contexte;
    private final transient LoginController loginController;
    private final transient UtilisateurDetailsDto utilisateur;
    private final CardLayout cartes = new CardLayout();
    private final JPanel centre = new JPanel(cartes);
    private final JPanel entrees = new JPanel();
    private final Map<String, JButton> boutons = new LinkedHashMap<>();
    private final Map<String, Runnable> ouvertures = new LinkedHashMap<>();
    private final List<Runnable> actualisations = new ArrayList<>();
    private String premierModule;

    public MainFrame(ApplicationContext contexte) {
        super("DentalSoft");
        this.contexte = contexte;
        this.loginController = contexte.getBean(LoginController.class);
        this.utilisateur = loginController.utilisateurConnecte();
        if (utilisateur == null) {
            throw new IllegalStateException("MainFrame ouverte sans utilisateur connecté");
        }
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(construireMenu(), BorderLayout.WEST);
        JPanel corps = new JPanel(new BorderLayout());
        corps.setBackground(Charte.FOND);
        corps.add(construireBarreHaut(), BorderLayout.NORTH);
        centre.setBackground(Charte.FOND);
        corps.add(centre, BorderLayout.CENTER);
        add(corps, BorderLayout.CENTER);

        enregistrerModules();

        if (premierModule != null) {
            afficher(premierModule);
        } else {
            centre.add(new JLabel("Aucun module autorisé pour ce rôle.", SwingConstants.CENTER), "vide");
            cartes.show(centre, "vide");
        }
        setMinimumSize(new Dimension(1160, 740));
        Dimension ecran = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1450, ecran.width), Math.min(900, ecran.height - 45));
        setLocationRelativeTo(null);
    }

    /**
     * Écrans disponibles et rôles autorisés (les services revérifient les droits de leur côté).
     * Un écran n'est construit que si l'utilisateur connecté y a droit. L'ordre des blocs est l'ordre du menu.
     */
    private void enregistrerModules() {
        DashboardPanel dashboard = null;
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Aya
            dashboard = new DashboardPanel(contexte.getBean(DashboardController.class), utilisateur,
                    autorise(Role.MEDECIN) ? contexte.getBean(ChargeController.class) : null);
            ajouterModule("Tableau de bord", dashboard, dashboard::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Patients (module DentalPro)
            PatientWorkspacePanel patients = new PatientWorkspacePanel(contexte.getBean(PatientController.class),
                    utilisateur, contexte.getBean(RendezVousController.class));
            ajouterModule("Patients", patients, patients::recharger);
        }
        // le schéma dentaire (Abdelaziz) s'affiche dans la consultation : onglet et choix de la dent d'un acte
        ConsultationPanel consultations = autorise(Role.MEDECIN)
                ? new ConsultationPanel(contexte.getBean(ConsultationController.class),
                        contexte.getBean(SchemaDentaireController.class)) : null;
        if (consultations != null) {                                         // Marouan : consultations (secret médical)
            ajouterModule("Consultations", consultations, consultations::recharger);
        }
        if (autorise(Role.MEDECIN)) {                                        // Abdelaziz : certificats (secret médical)
            CertificatPanel certificats = new CertificatPanel(contexte.getBean(CertificatController.class));
            ajouterModule("Certificats", certificats, certificats::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Zakaria
            FacturationPanel facturation = new FacturationPanel(contexte.getBean(FacturationController.class));
            ajouterModule("Facturation", facturation, facturation::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Abdelaziz : rappels WhatsApp / SMS
            RappelPanel rappels = new RappelPanel(contexte.getBean(RappelController.class));
            ajouterModule("Rappels", rappels, rappels::recharger);
        }
        if (autorise(Role.MEDECIN)) {                                        // Aya
            Runnable rechargerDashboard = dashboard == null ? () -> { } : dashboard::recharger;
            ChargePanel charges = new ChargePanel(contexte.getBean(ChargeController.class), rechargerDashboard);
            ajouterModule("Charges", charges, charges::recharger);
        }
        if (autorise(Role.MEDECIN)) {                                        // Hamza (secret médical)
            OrdonnancePanel ordonnances = new OrdonnancePanel(contexte.getBean(OrdonnanceController.class));
            ajouterModule("Ordonnances", ordonnances, ordonnances::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Abdelaziz : stock des produits
            StockPanel stock = new StockPanel(contexte.getBean(StockController.class));
            ajouterModule("Stock", stock, stock::recharger);
        }
        if (autorise(Role.ADMIN)) {                                          // Abdelaziz
            UtilisateurPanel utilisateurs = new UtilisateurPanel(contexte.getBean(UtilisateurController.class), utilisateur);
            ajouterModule("Utilisateurs", utilisateurs, utilisateurs::recharger);
        }
        // Les deux entrées partagent le même calendrier et le même formulaire JavaFX.
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {
            var agenda = new AgendaPanel(
                    contexte.getBean(RendezVousController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.AgendaReferentielController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.AccueilSansRdvController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.IndisponibiliteController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.ModificationRdvController.class),
                    contexte.getBean(ma.emsi.cabinet.service.api.utilisateur.SessionService.class),
                    () -> naviguer(SALLE));
            ajouterModule("Agenda", agenda, () -> agenda.ouvrirDepuisMenu(AgendaPanel.Rubrique.AGENDA));
            var compteur = new Pastille("…", Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX);
            compteur.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            var salle = new SalleAttentePanel(contexte.getBean(RendezVousController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.AgendaReferentielController.class), utilisateur,
                    () -> {
                        afficher("Agenda");
                        agenda.ouvrirDepuisMenu(AgendaPanel.Rubrique.ACCUEIL);
                    },
                    passage -> {
                        if (consultations != null) {
                            afficher("Consultations");
                            consultations.ouvrirDepuisSalle(passage);
                        }
                    },
                    n -> compteur.setText(n < 0 ? "—" : n > 99 ? "99+" : Integer.toString(n)));
            ajouterModule(SALLE, salle, salle::recharger);
            JButton entreeSalle = boutons.get(SALLE);
            entreeSalle.setLayout(new BorderLayout());
            entreeSalle.add(compteur, BorderLayout.EAST);
            agenda.addPropertyChangeListener(AgendaPanel.FILE_ACTUALISEE, evenement -> {
                if (salle.isShowing()) salle.recharger();
                else {
                    int n = (int) evenement.getNewValue();
                    compteur.setText(n > 99 ? "99+" : Integer.toString(n));
                }
            });
            ajouterEntree("Indisponibilités", () -> {
                cartes.show(centre, "Agenda");
                agenda.ouvrirDepuisMenu(AgendaPanel.Rubrique.INDISPONIBILITES);
            });
            // Le bouton Retour et l’historique de l’agenda peuvent aussi changer de rubrique.
            agenda.addPropertyChangeListener(AgendaPanel.RUBRIQUE_ACTIVE, evenement -> {
                if (agenda.isVisible()) {
                    selectionnerEntree(evenement.getNewValue() == AgendaPanel.Rubrique.INDISPONIBILITES
                            ? "Indisponibilités" : "Agenda");
                }
            });
        }

        if (dashboard != null) {                                             // raccourcis du tableau de bord
            for (String module : List.of("Patients", "Consultations", "Facturation", "Charges")) {
                if (ouvertures.containsKey(module)) {
                    dashboard.ajouterRaccourci(module, iconeDuModule(module), () -> naviguer(module));
                }
            }
        }
    }

    /** Vrai si l'utilisateur connecté a l'un des rôles donnés. */
    public final boolean autorise(Role... roles) {
        for (Role r : roles) {
            if (utilisateur.role() == r) {
                return true;
            }
        }
        return false;
    }

    /**
     * Ajoute un écran au menu.
     * @param aLAffichage action lancée à chaque ouverture de l'écran (rechargement des données), peut être null
     */
    public final void ajouterModule(String nom, JPanel panneau, Runnable aLAffichage) {
        centre.add(panneau, nom);
        ajouterEntree(nom, () -> {
            afficher(nom);
            if (aLAffichage != null) {
                aLAffichage.run();
            }
        });
        if (premierModule == null) {
            premierModule = nom;
            if (aLAffichage != null) {
                actualisations.add(aLAffichage);
            }
        }
    }

    private void ajouterEntree(String nom, Runnable ouvrir) {
        ouvertures.put(nom, ouvrir);
        entrees.add(boutonMenu(nom, ouvrir));
        entrees.add(Box.createVerticalStrut(4));
    }

    /** Ouvre un écran comme un clic dans le menu (utilisé par les raccourcis du tableau de bord). */
    public final void naviguer(String nom) {
        Runnable ouvrir = ouvertures.get(nom);
        if (ouvrir != null) {
            ouvrir.run();
        }
    }

    private void afficher(String nom) {
        cartes.show(centre, nom);
        selectionnerEntree(nom);
    }

    private void selectionnerEntree(String nom) {
        boutons.forEach((titre, bouton) -> {
            boolean actif = titre.equals(nom);
            bouton.putClientProperty(BoutonUI.ACTIF, actif);
            bouton.setIcon(Theme.symbol(iconeDuModule(titre), 19, actif ? Charte.TEXTE_INVERSE : Charte.TEXTE_DOUX));
            bouton.setFont(Charte.police(actif ? Font.BOLD : Font.PLAIN, 14));
            bouton.repaint();
        });
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible) {
            actualisations.forEach(Runnable::run);      // premier écran : chargement initial
            actualisations.clear();
        }
    }

    /** Icône Lucide de chaque entrée du menu. */
    static Symbol iconeDuModule(String module) {
        return switch (module) {
            case "Tableau de bord" -> Symbol.DASHBOARD;
            case "Patients" -> Symbol.SEX;
            case "Consultations" -> Symbol.CONSULTATION;
            case "Facturation" -> Symbol.INVOICE;
            case "Rappels" -> Symbol.PHONE;
            case "Charges" -> Symbol.FINANCE;
            case "Stock" -> Symbol.PACKAGE;
            case "Utilisateurs" -> Symbol.INSURANCE;
            case "Agenda" -> Symbol.APPOINTMENT;
            case SALLE -> Symbol.USER_CHECK;
            case "Indisponibilités" -> Symbol.CLOCK;
            case "Ordonnances" -> Symbol.PRESCRIPTION;
            case "Certificats" -> Symbol.CERTIFICATE;
            default -> Symbol.DOSSIER;
        };
    }

    // ------------------------------------------------------------------ barre du haut

    private JPanel construireBarreHaut() {
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(Charte.SURFACE);
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(14, 28, 14, 28)));

        JPanel accueil = new JPanel(new GridLayout(2, 1, 0, 2));
        accueil.setOpaque(false);
        accueil.add(texte("Bonjour, " + utilisateur.nomComplet(), Font.BOLD, 19, Charte.TEXTE));
        String jour = JOUR.withLocale(Traducteur.langue().locale()).format(LocalDate.now());
        accueil.add(texte(Character.toUpperCase(jour.charAt(0)) + jour.substring(1), Font.PLAIN, 13, Charte.TEXTE_DOUX));
        barre.add(accueil, BorderLayout.WEST);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        droite.setOpaque(false);
        droite.add(new ChoixLangue(this::rouvrirDansLaLangue));            // français, anglais, arabe
        droite.add(new Pastille(libelleRole(utilisateur.role()), Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX));
        JLabel avatar = new JLabel(Pictos.avatarDegrade(utilisateur.nomComplet(), 38));
        avatar.setToolTipText(utilisateur.nomComplet() + " (" + utilisateur.login() + ")");
        droite.add(avatar);
        JPanel aligne = new JPanel(new java.awt.GridBagLayout());
        aligne.setOpaque(false);
        aligne.add(droite);
        barre.add(aligne, BorderLayout.EAST);
        return barre;
    }

    /** Nouvelle langue : la fenêtre est reconstruite (textes, police, sens d'écriture), la session reste ouverte. */
    private void rouvrirDansLaLangue() {
        DentalTheme.reinstaller();
        MainFrame nouvelle = new MainFrame(contexte);
        nouvelle.setBounds(getBounds());
        nouvelle.setExtendedState(getExtendedState());
        nouvelle.setVisible(true);
        dispose();
    }

    // ------------------------------------------------------------------ menu latéral

    private JPanel construireMenu() {
        JPanel menu = new JPanel(new BorderLayout(0, 18));
        menu.setBackground(Charte.SURFACE);
        menu.setPreferredSize(new Dimension(248, 0));
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Charte.BORDURE),
                BorderFactory.createEmptyBorder(22, 16, 18, 16)));

        JPanel marque = new JPanel(new BorderLayout(12, 0));
        marque.setOpaque(false);
        marque.setBorder(BorderFactory.createEmptyBorder(0, 6, 8, 0));
        marque.add(new JLabel(Pictos.logo(DashboardStyle.icon("tooth", Charte.TEXTE_INVERSE, 24), 42)), BorderLayout.WEST);
        JPanel nom = new JPanel(new GridLayout(2, 1, 0, 0));
        nom.setOpaque(false);
        nom.add(texte("DentalSoft", Font.BOLD, 19, Charte.TEXTE));
        nom.add(texte("Cabinet dentaire", Font.PLAIN, 12, Charte.TEXTE_DOUX));
        marque.add(nom, BorderLayout.CENTER);
        menu.add(marque, BorderLayout.NORTH);

        entrees.setLayout(new BoxLayout(entrees, BoxLayout.Y_AXIS));
        entrees.setOpaque(false);
        JLabel section = texte("MENU", Font.BOLD, 11, Charte.TEXTE_DOUX);
        if (!Traducteur.langue().droiteAGauche()) {           // l'espacement des lettres casserait l'arabe
            section.setFont(section.getFont().deriveFont(Map.of(TextAttribute.TRACKING, 0.12)));
        }
        section.setBorder(BorderFactory.createEmptyBorder(0, 10, 8, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        entrees.add(section);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(entrees, BorderLayout.NORTH);
        menu.add(haut, BorderLayout.CENTER);

        menu.add(construirePiedMenu(), BorderLayout.SOUTH);
        return menu;
    }

    private JButton boutonMenu(String nom, Runnable action) {
        JButton b = new JButton(nom);
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.MENU);
        b.setIcon(Theme.symbol(iconeDuModule(nom), 19, Charte.TEXTE_DOUX));
        b.setIconTextGap(12);
        b.setFont(Charte.police(Font.PLAIN, 14));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.addActionListener(e -> action.run());
        boutons.put(nom, b);
        return b;
    }

    /** Carte de l'utilisateur connecté et bouton de déconnexion. */
    private JPanel construirePiedMenu() {
        JPanel pied = new JPanel(new BorderLayout(0, 10));
        pied.setOpaque(false);

        JPanel carte = new JPanel(new BorderLayout(10, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Charte.SURFACE_ALTERNEE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.setColor(Charte.BORDURE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.dispose();
            }
        };
        carte.setOpaque(false);
        carte.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        carte.add(new JLabel(Pictos.avatarDegrade(utilisateur.nomComplet(), 36)), BorderLayout.WEST);
        JPanel identite = new JPanel(new GridLayout(2, 1, 0, 1));
        identite.setOpaque(false);
        identite.add(texte(utilisateur.nomComplet(), Font.BOLD, 13, Charte.TEXTE));
        identite.add(texte(libelleRole(utilisateur.role()), Font.PLAIN, 12, Charte.TEXTE_DOUX));
        carte.add(identite, BorderLayout.CENTER);
        pied.add(carte, BorderLayout.CENTER);

        JButton deconnexion = new JButton("Déconnexion", Theme.symbol(Symbol.LOGOUT, 18, Charte.ROUGE));
        deconnexion.putClientProperty(BoutonUI.VARIANTE, BoutonUI.FANTOME);
        deconnexion.setForeground(Charte.ROUGE);
        deconnexion.setFont(Charte.police(Font.BOLD, 14));
        deconnexion.setHorizontalAlignment(SwingConstants.LEFT);
        deconnexion.setIconTextGap(12);
        deconnexion.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        deconnexion.addActionListener(e -> seDeconnecter());
        pied.add(deconnexion, BorderLayout.SOUTH);
        return pied;
    }

    private static String libelleRole(Role role) {
        return switch (role) {
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
            case ADMIN -> "Administrateur";
        };
    }

    private static JLabel texte(String texte, int style, float taille, java.awt.Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(style, taille));
        l.setForeground(couleur);
        return l;
    }

    private void seDeconnecter() {
        loginController.deconnecter();
        new LoginFrame(contexte).setVisible(true);
        dispose();
    }
}
