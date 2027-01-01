package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.font.TextAttribute;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.AccueilSansRdvController;
import ma.emsi.cabinet.controller.AgendaReferentielController;
import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.controller.DashboardController;
import ma.emsi.cabinet.controller.IndisponibiliteController;
import ma.emsi.cabinet.controller.ModificationRdvController;
import ma.emsi.cabinet.controller.RendezVousController;
import ma.emsi.cabinet.controller.cabinet.CabinetController;
import ma.emsi.cabinet.controller.caisse.CaisseController;
import ma.emsi.cabinet.controller.certificat.CertificatController;
import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.controller.notification.NotificationController;
import ma.emsi.cabinet.controller.ordonnance.OrdonnanceController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.controller.rappel.RappelController;
import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.controller.utilisateur.LoginController;
import ma.emsi.cabinet.controller.utilisateur.UtilisateurController;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.view.agenda.AgendaPanel;
import ma.emsi.cabinet.view.agenda.SalleAttentePanel;
import ma.emsi.cabinet.view.cabinet.CabinetPanel;
import ma.emsi.cabinet.view.caisse.CaissePanel;
import ma.emsi.cabinet.view.certificat.CertificatPanel;
import ma.emsi.cabinet.view.consultation.ConsultationPanel;
import ma.emsi.cabinet.view.facturation.FacturationPanel;
import ma.emsi.cabinet.view.langue.ChoixLangue;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.notification.ClocheNotifications;
import ma.emsi.cabinet.view.ordonnance.OrdonnancePanel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.patient.PatientWorkspacePanel;
import ma.emsi.cabinet.view.rappel.RappelPanel;
import ma.emsi.cabinet.view.stock.StockPanel;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.DentalTheme;
import ma.emsi.cabinet.view.theme.PanneauDefilant;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.view.theme.Pictos;
import ma.emsi.cabinet.view.utilisateur.LoginFrame;
import ma.emsi.cabinet.view.utilisateur.UtilisateurPanel;
import ma.emsi.cabinet.controller.patient.SuiviPatientController;

/**
 * Fenêtre principale : menu latéral selon le rôle, barre du haut, et zone centrale où s'affiche
 * l'écran du module choisi. Elle rassemble les écrans de tous les modules intégrés.
 *
 * <p>Pour ajouter l'écran d'un module, l'intégrateur ajoute un bloc dans {@link #enregistrerModules()}.
 * L'icône du menu se choisit dans {@link #iconeDuModule(String)}.</p>
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int ESPACE_MENU = 4;
    private static final int TAILLE_ICONE_MENU = 19;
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
    private final transient Map<JPanel, Runnable> ecransSuivis = new LinkedHashMap<>();  // rechargés quand une autre session agit
    private final JLabel nomCabinet = new JLabel("Cabinet dentaire");
    private FacturationPanel facturation;
    private SalleAttentePanel salle;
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
        afficherNomDuCabinet();

        if (premierModule != null) {
            afficher(premierModule);
        } else {
            centre.add(new JLabel("Aucun module autorisé pour ce rôle.", SwingConstants.CENTER), "vide");
            cartes.show(centre, "vide");
        }
        dimensionner();
    }

    /** Taille adaptée à l'écran : sur un petit écran (ou un zoom Windows de 125 ou 150 %), la fenêtre est agrandie. */
    private void dimensionner() {
        Rectangle utile = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1160, utile.width), Math.min(700, utile.height)));
        setSize(Math.min(1450, utile.width), Math.min(900, utile.height));
        setLocationRelativeTo(null);
        if (utile.width < 1600 || utile.height < 950) {
            setExtendedState(MAXIMIZED_BOTH);
        }
    }

    /**
     * Écrans disponibles et rôles autorisés (les services revérifient les droits de leur côté).
     * Un écran n'est construit que si l'utilisateur connecté y a droit. L'ordre des blocs est l'ordre du menu.
     */
    private void enregistrerModules() {
        boolean medecin = autorise(Role.MEDECIN);
        boolean soins = autorise(Role.MEDECIN, Role.SECRETAIRE);
        if (autorise(Role.ADMIN)) {                                          // Abdelaziz : cabinet, puis comptes
            CabinetPanel cabinet = new CabinetPanel(contexte.getBean(CabinetController.class),
                    c -> nomCabinet.setText(c.nom()));
            ajouterModule("Cabinet", cabinet, cabinet::recharger);
            UtilisateurPanel utilisateurs = new UtilisateurPanel(contexte.getBean(UtilisateurController.class), utilisateur);
            ajouterModule("Utilisateurs", utilisateurs, utilisateurs::recharger);
        }
        if (!soins) {
            return;
        }

        // ----- accueil et patients
        DashboardPanel dashboard = new DashboardPanel(contexte.getBean(DashboardController.class), utilisateur,
                medecin ? contexte.getBean(ChargeController.class) : null);  // Aya
        ajouterModule("Tableau de bord", dashboard, dashboard::recharger);
        ecransSuivis.put(dashboard, dashboard::recharger);
        PatientWorkspacePanel patients = new PatientWorkspacePanel(contexte.getBean(PatientController.class),
                utilisateur, contexte.getBean(RendezVousController.class),
                contexte.getBean(SuiviPatientController.class));            // module DentalPro
        ajouterModule("Patients", patients, patients::recharger);

        // ----- agenda et salle d'attente (Souhaila) ; la salle ouvre la consultation du patient appelé
        ConsultationPanel consultations = medecin
                ? new ConsultationPanel(contexte.getBean(ConsultationController.class),
                        contexte.getBean(SchemaDentaireController.class)) : null;
        ajouterAgenda(consultations);

        // ----- soins : médecin seulement (secret médical)
        if (medecin) {
            ajouterModule("Consultations", consultations, consultations::recharger);           // Marouan
            OrdonnancePanel ordonnances = new OrdonnancePanel(contexte.getBean(OrdonnanceController.class));
            ajouterModule("Ordonnances", ordonnances, ordonnances::recharger);                 // Hamza
            CertificatPanel certificats = new CertificatPanel(contexte.getBean(CertificatController.class));
            ajouterModule("Certificats", certificats, certificats::recharger);                 // Abdelaziz
        }

        // ----- argent et gestion
        facturation = new FacturationPanel(contexte.getBean(FacturationController.class));     // Zakaria
        ajouterModule("Facturation", facturation, facturation::recharger);
        ecransSuivis.put(facturation, facturation::recharger);
        CaissePanel caisse = new CaissePanel(contexte.getBean(CaisseController.class));         // Abdelaziz
        ajouterModule("Caisse", caisse, caisse::aujourdhui);
        ecransSuivis.put(caisse, caisse::recharger);
        if (medecin) {
            ChargePanel charges = new ChargePanel(contexte.getBean(ChargeController.class), dashboard::recharger);
            ajouterModule("Charges", charges, charges::recharger);                             // Aya
        }
        RappelPanel rappels = new RappelPanel(contexte.getBean(RappelController.class));       // Abdelaziz
        ajouterModule("Rappels", rappels, rappels::recharger);
        StockPanel stock = new StockPanel(contexte.getBean(StockController.class));            // Abdelaziz
        ajouterModule("Stock", stock, stock::recharger);

        for (String module : List.of("Patients", "Agenda", "Consultations", "Facturation", "Caisse", "Charges")) {
            if (ouvertures.containsKey(module)) {                            // raccourcis du tableau de bord
                dashboard.ajouterRaccourci(module, iconeDuModule(module), () -> naviguer(module));
            }
        }
    }

    /** Agenda, salle d'attente et indisponibilités partagent le même calendrier JavaFX. */
    private void ajouterAgenda(ConsultationPanel consultations) {
        AgendaPanel agenda = new AgendaPanel(
                contexte.getBean(RendezVousController.class),
                contexte.getBean(AgendaReferentielController.class),
                contexte.getBean(AccueilSansRdvController.class),
                contexte.getBean(IndisponibiliteController.class),
                contexte.getBean(ModificationRdvController.class),
                contexte.getBean(CabinetController.class),
                contexte.getBean(SessionService.class),
                () -> naviguer(SALLE));
        ajouterModule("Agenda", agenda, () -> agenda.ouvrirDepuisMenu(AgendaPanel.Rubrique.AGENDA));

        Pastille compteur = new Pastille("…", Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX);
        compteur.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        salle = new SalleAttentePanel(contexte.getBean(RendezVousController.class),
                contexte.getBean(AgendaReferentielController.class), utilisateur,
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
        ecransSuivis.put(salle, salle::recharger);
        JButton entreeSalle = boutons.get(SALLE);
        entreeSalle.setLayout(new BorderLayout());
        entreeSalle.add(compteur, BorderLayout.LINE_END);
        agenda.addPropertyChangeListener(AgendaPanel.FILE_ACTUALISEE, evenement -> {
            if (salle.isShowing()) {
                salle.recharger();
            } else {
                int n = (int) evenement.getNewValue();
                compteur.setText(n > 99 ? "99+" : Integer.toString(n));
            }
        });
        ajouterEntree("Indisponibilités", () -> {
            cartes.show(centre, "Agenda");
            agenda.ouvrirDepuisMenu(AgendaPanel.Rubrique.INDISPONIBILITES);
        });
        // Le bouton Retour et l'historique de l'agenda peuvent aussi changer de rubrique.
        agenda.addPropertyChangeListener(AgendaPanel.RUBRIQUE_ACTIVE, evenement -> {
            if (agenda.isVisible()) {
                selectionnerEntree(evenement.getNewValue() == AgendaPanel.Rubrique.INDISPONIBILITES
                        ? "Indisponibilités" : "Agenda");
            }
        });
    }

    // ------------------------------------------------------------------ notifications

    /** La notification choisie ouvre l'écran où agir. */
    private void ouvrirNotification(NotificationDto n) {
        switch (n.type()) {
            case PATIENT_ARRIVE, PATIENT_APPELE -> naviguer(SALLE);
            case SITUATION_FINANCIERE -> {
                afficher("Facturation");
                facturation.facturer(n.idReference());
            }
            case PAIEMENT_RECU -> naviguer("Facturation");
        }
    }

    /** Une autre session vient d'agir : l'écran affiché et le compteur de la salle d'attente se mettent à jour. */
    private void rafraichir() {
        if (!salle.isShowing()) {
            salle.recharger();
        }
        ecransSuivis.forEach((ecran, recharger) -> {
            if (ecran.isShowing()) {
                recharger.run();
            }
        });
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
        entrees.add(Box.createVerticalStrut(ESPACE_MENU));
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

    /** Nom choisi par l'administrateur, lu en arrière-plan ; « Cabinet dentaire » tant qu'il n'existe pas. */
    private void afficherNomDuCabinet() {
        CabinetController cabinet = contexte.getBean(CabinetController.class);
        new SwingWorker<Optional<CabinetDto>, Void>() {
            @Override
            protected Optional<CabinetDto> doInBackground() {
                return cabinet.cabinet();
            }

            @Override
            protected void done() {
                try {
                    get().ifPresent(c -> {
                        nomCabinet.setText(c.nom());
                        nomCabinet.setToolTipText(c.nom());
                    });
                } catch (java.util.concurrent.ExecutionException e) {
                    // base injoignable : le nom par défaut reste affiché
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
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
            case "Cabinet" -> Symbol.HOME;
            case "Caisse" -> Symbol.CASH;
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
        if (!autorise(Role.ADMIN)) {
            droite.add(new ClocheNotifications(this, contexte.getBean(NotificationController.class),
                    this::ouvrirNotification, this::rafraichir));
        }
        droite.add(new ChoixLangue(this::rouvrirDansLaLangue));            // français, anglais, arabe
        droite.add(new Pastille(utilisateur.role().libelle(), Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX));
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
        nomCabinet.setFont(Charte.police(Font.PLAIN, 12));
        nomCabinet.setForeground(Charte.TEXTE_DOUX);
        nom.add(nomCabinet);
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
        JPanel haut = new PanneauDefilant();                  // petit écran : les entrées défilent
        haut.setLayout(new BorderLayout());
        haut.setOpaque(false);
        haut.add(entrees, BorderLayout.NORTH);
        JScrollPane defilement = new JScrollPane(haut, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(16);
        defilement.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                resserrerMenu(defilement.getViewport().getHeight() - section.getHeight());
            }
        });
        menu.add(defilement, BorderLayout.CENTER);

        menu.add(construirePiedMenu(), BorderLayout.SOUTH);
        return menu;
    }

    /** Écran peu haut : les entrées du menu se resserrent pour rester toutes visibles, avant de défiler. */
    private void resserrerMenu(int hauteur) {
        int parEntree = hauteur / Math.max(1, boutons.size()) - ESPACE_MENU;
        int marge = Math.clamp((parEntree - TAILLE_ICONE_MENU) / 2, 5, 11);
        for (JButton b : boutons.values()) {
            b.setBorder(BorderFactory.createEmptyBorder(marge, 14, marge, 14));
        }
        entrees.revalidate();
    }

    private JButton boutonMenu(String nom, Runnable action) {
        JButton b = new JButton(nom);
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.MENU);
        b.setIcon(Theme.symbol(iconeDuModule(nom), TAILLE_ICONE_MENU, Charte.TEXTE_DOUX));
        b.setIconTextGap(12);
        b.setFont(Charte.police(Font.PLAIN, 14));
        b.setHorizontalAlignment(SwingConstants.LEADING);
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
        identite.add(texte(utilisateur.role().libelle(), Font.PLAIN, 12, Charte.TEXTE_DOUX));
        carte.add(identite, BorderLayout.CENTER);
        pied.add(carte, BorderLayout.CENTER);

        JButton deconnexion = new JButton("Déconnexion", Theme.symbol(Symbol.LOGOUT, 18, Charte.ROUGE));
        deconnexion.putClientProperty(BoutonUI.VARIANTE, BoutonUI.FANTOME);
        deconnexion.setForeground(Charte.ROUGE);
        deconnexion.setFont(Charte.police(Font.BOLD, 14));
        deconnexion.setHorizontalAlignment(SwingConstants.LEADING);
        deconnexion.setIconTextGap(12);
        deconnexion.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        deconnexion.addActionListener(e -> seDeconnecter());
        pied.add(deconnexion, BorderLayout.SOUTH);
        return pied;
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
