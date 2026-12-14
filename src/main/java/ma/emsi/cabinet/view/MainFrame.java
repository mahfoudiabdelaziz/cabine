package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.LoginController;
import ma.emsi.cabinet.controller.UtilisateurController;
import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.controller.ordonnance.OrdonnanceController;
import ma.emsi.cabinet.controller.patient.PatientController;
import ma.emsi.cabinet.dto.response.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.view.consultation.ConsultationPanel;
import ma.emsi.cabinet.view.ordonnance.OrdonnancePanel;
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
    private final JPanel menu = new JPanel();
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
        add(construireBarreHaut(), BorderLayout.NORTH);
        add(construireMenu(), BorderLayout.WEST);
        add(centre, BorderLayout.CENTER);

        enregistrerModules();
        ajouterBoutonMenu("Déconnexion", this::seDeconnecter);

        if (premierModule != null) {
            afficher(premierModule);
        } else {
            centre.add(new JLabel("Aucun module autorisé pour ce rôle.", JLabel.CENTER), "vide");
            cartes.show(centre, "vide");
        }
        setMinimumSize(new Dimension(1100, 720));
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
        if (autorise(Role.MEDECIN)) {                                        // Hamza (secret médical)
            OrdonnancePanel ordonnances = new OrdonnancePanel(contexte.getBean(OrdonnanceController.class));
            ajouterModule("Ordonnances", ordonnances, ordonnances::recharger);
        }
        // Chaque membre ajoute ici le bloc de son écran, dans sa Pull Request. Exemples :
        //
        // Aya : tableau de bord et charges
        // if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {
        //     DashboardPanel dashboard = new DashboardPanel(contexte.getBean(DashboardController.class), utilisateur);
        //     ajouterModule("Tableau de bord", dashboard, dashboard::recharger);
        // }
        //
        // Souhaila : rendez-vous
        // if (autorise(Role.MEDECIN, Role.SECRETAIRE)) {
        //     ajouterModule("Rendez-vous", new RendezVousPanel(contexte.getBean(RendezVousController.class)), null);
        // }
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
        barre.setBackground(Color.WHITE);
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xDC, 0xE8, 0xEB)),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        barre.add(new JLabel("Bienvenue, " + utilisateur.nomComplet() + " (" + utilisateur.role() + ")"), BorderLayout.EAST);
        return barre;
    }

    private JPanel construireMenu() {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Ui.MENU);
        menu.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));
        menu.setPreferredSize(new Dimension(210, 0));
        JLabel marque = new JLabel("DentalSoft");
        marque.setForeground(Color.WHITE);
        marque.setFont(marque.getFont().deriveFont(Font.BOLD, 22f));
        marque.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(marque);
        menu.add(Box.createVerticalStrut(20));
        return menu;
    }

    private void ajouterBoutonMenu(String texte, Runnable action) {
        JButton b = new JButton(texte);
        b.setBackground(Ui.MENU_BOUTON);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.addActionListener(e -> action.run());
        menu.add(b);
        menu.add(Box.createVerticalStrut(8));
    }

    private void seDeconnecter() {
        loginController.deconnecter();
        new LoginFrame(contexte).setVisible(true);
        dispose();
    }
}
