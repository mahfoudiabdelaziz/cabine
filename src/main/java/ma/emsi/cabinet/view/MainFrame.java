package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import javax.swing.SwingConstants;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.controller.DashboardController;
import ma.emsi.cabinet.controller.LoginController;
import ma.emsi.cabinet.controller.UtilisateurController;
import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.dto.response.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.view.consultation.ConsultationPanel;
import ma.emsi.cabinet.view.facturation.FacturationPanel;
import ma.emsi.cabinet.view.patient.PatientWorkspacePanel;

/**
 * Fenêtre principale (module d'Aya, migré de JavaFX vers Swing) : menu latéral selon le rôle + zone centrale.
 * Elle rassemble les écrans de tous les modules intégrés.
 *
 * <p>Pour ajouter l'écran d'un module, l'intégrateur ajoute un bloc dans {@link #enregistrerModules()}.</p>
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ApplicationContext contexte;
    private final transient LoginController loginController;
    private final transient UtilisateurDetailsDto utilisateur;
    private final CardLayout cartes = new CardLayout();
    private final JPanel centre = new JPanel(cartes);
    private final JPanel menu = new JPanel() {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D a=(Graphics2D)g.create(); DashboardStyle.smooth(a);
            a.setPaint(new GradientPaint(0,0,new Color(0x042E39),getWidth(),getHeight(),new Color(0x00646A)));
            a.fillRect(0,0,getWidth(),getHeight());
            a.setColor(new Color(255,255,255,18));a.fillOval(-80,getHeight()-200,290,240);
            a.dispose();
        }
    };
    private final Map<String,JButton> boutons = new LinkedHashMap<>();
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
        corps.add(construireBarreHaut(), BorderLayout.NORTH);
        corps.add(centre, BorderLayout.CENTER);
        add(corps, BorderLayout.CENTER);

        enregistrerModules();
        ajouterBoutonMenu("Déconnexion", this::seDeconnecter);

        if (premierModule != null) {
            afficher(premierModule);
        } else {
            centre.add(new JLabel("Aucun module autorisé pour ce rôle.", JLabel.CENTER), "vide");
            cartes.show(centre, "vide");
        }
        setMinimumSize(new Dimension(1160, 740));
        setSize(1450, 900);
        Dimension ecran = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1450, ecran.width), Math.min(900, ecran.height - 45));
        setLocationRelativeTo(null);
    }

    /**
     * Écrans disponibles et rôles autorisés (les services revérifient les droits de leur côté).
     * Un écran n'est construit que si l'utilisateur connecté y a droit.
     */
    private void enregistrerModules() {
        if (autorise(Role.ADMIN)) {                                          // Abdelaziz
            UtilisateurPanel utilisateurs = new UtilisateurPanel(contexte.getBean(UtilisateurController.class), utilisateur);
            ajouterModule("Utilisateurs", utilisateurs, utilisateurs::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Patients (module DentalPro)
            PatientWorkspacePanel patients = new PatientWorkspacePanel(contexte.getBean(PatientController.class), utilisateur);
            ajouterModule("Patients", patients, patients::recharger);
        }
        if (autorise(Role.MEDECIN)) {                                        // Marouan : consultations (secret médical)
            ConsultationPanel consultations = new ConsultationPanel(contexte.getBean(ConsultationController.class));
            ajouterModule("Consultations", consultations, consultations::recharger);
        }
        // Chaque membre ajoute ici le bloc de son écran, dans sa Pull Request. Exemples :
        //
        DashboardPanel dashboard = null;
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Aya
            dashboard = new DashboardPanel(contexte.getBean(DashboardController.class), utilisateur,
                    autorise(Role.MEDECIN) ? contexte.getBean(ChargeController.class) : null);
            ajouterModule("Tableau de bord", dashboard, dashboard::recharger);
        }
        if (autorise(Role.MEDECIN)) {                                        // Aya
            Runnable rechargerDashboard = dashboard == null ? () -> { } : dashboard::recharger;
            ChargePanel charges = new ChargePanel(contexte.getBean(ChargeController.class), rechargerDashboard);
            ajouterModule("Charges", charges, charges::recharger);
        }
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {                       // Zakaria
            FacturationPanel facturation = new FacturationPanel(contexte.getBean(FacturationController.class));
            ajouterModule("Facturation", facturation, facturation::recharger);
        }
        //
        // Souhaila : rendez-vous (CalendarFX embarqué dans Swing)
        if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {
            var agenda = new ma.emsi.cabinet.view.agenda.AgendaPanel(
                    contexte.getBean(ma.emsi.cabinet.controller.RendezVousController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.AgendaReferentielController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.AccueilSansRdvController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.IndisponibiliteController.class),
                    contexte.getBean(ma.emsi.cabinet.controller.ModificationRdvController.class),
                    contexte.getBean(ma.emsi.cabinet.service.api.SessionService.class),
                    contexte.getBean(ma.emsi.cabinet.view.agenda.AgendaPatientBridge.class),
                    () -> { JButton b = boutons.get("Consultations"); if (b != null) b.doClick(); });
            ajouterModule("Rendez-vous", agenda, agenda::recharger);
        }
        //
        // Zakaria : facturation
        // if (autorise(Role.MEDECIN, Role.SECRETAIRE)) { ... }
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
        ajouterBoutonMenu(nom, () -> {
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

    private void afficher(String nom) {
        cartes.show(centre, nom);
        boutons.forEach((titre, bouton) -> bouton.setBackground(titre.equals(nom) ? DashboardStyle.TEAL : new Color(0x164C55)));
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible) {
            actualisations.forEach(Runnable::run);      // premier écran : chargement initial
            actualisations.clear();
        }
    }

    private JPanel construireBarreHaut() {
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(DashboardStyle.BG);
        barre.setBorder(BorderFactory.createEmptyBorder(20, 24, 12, 24));
        JPanel texte=DashboardStyle.clear(new java.awt.GridLayout(2,1,0,3));
        texte.add(DashboardStyle.label("Bonjour, " + utilisateur.nomComplet(), 23, true, DashboardStyle.INK));
        texte.add(DashboardStyle.label("Voici un aperçu de l’activité de votre cabinet.", 14, false, DashboardStyle.MUTED));
        barre.add(texte, BorderLayout.WEST);
        JLabel profil=DashboardStyle.label(utilisateur.role().toString(),14,true,DashboardStyle.TEAL);
        profil.setIcon(DashboardStyle.icon("people",DashboardStyle.TEAL,26));barre.add(profil,BorderLayout.EAST);
        return barre;
    }

    private JPanel construireMenu() {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(26, 16, 18, 16));
        menu.setPreferredSize(new Dimension(236, 0));
        JLabel marque = DashboardStyle.label("DentalSoft",25,true,Color.WHITE);
        marque.setIcon(DashboardStyle.icon("tooth",Color.WHITE,40));
        marque.setAlignmentX(Component.LEFT_ALIGNMENT);menu.add(marque);
        JLabel sousTitre=DashboardStyle.label("Cabinet dentaire",13,false,new Color(0xB4DCDD));
        sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);menu.add(sousTitre);
        menu.add(Box.createVerticalStrut(36));
        return menu;
    }

    private void ajouterBoutonMenu(String texte, Runnable action) {
        JButton b = new JButton(texte);
        String icone=switch(texte){case "Charges"->"money";case "Utilisateurs"->"people";case "Déconnexion"->"logout";default->"dashboard";};
        b.setIcon(DashboardStyle.icon(icone,Color.WHITE,23));b.setIconTextGap(13);
        DashboardStyle.button(b);b.setBackground(new Color(0x164C55));
        b.setHorizontalAlignment(SwingConstants.LEFT);b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.addActionListener(e -> action.run());boutons.put(texte,b);
        if(texte.equals("Déconnexion")){
            menu.add(Box.createVerticalGlue());
            JLabel dent=new JLabel(DashboardStyle.icon("tooth",new Color(0xA5E7E4),96));
            dent.setAlignmentX(Component.LEFT_ALIGNMENT);menu.add(dent);menu.add(Box.createVerticalStrut(24));
        }
        menu.add(b);menu.add(Box.createVerticalStrut(10));
    }

    private void seDeconnecter() {
        loginController.deconnecter();
        new LoginFrame(contexte).setVisible(true);
        dispose();
    }
}
