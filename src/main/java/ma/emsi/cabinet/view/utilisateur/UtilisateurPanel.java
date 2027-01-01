package ma.emsi.cabinet.view.utilisateur;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import ma.emsi.cabinet.controller.utilisateur.UtilisateurController;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.utilisateur.UtilisateurTableModel;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;

/**
 * Écran « Utilisateurs » (ADMIN) : liste, création, modification, activation / désactivation.
 * Pas de suppression physique : un compte est désactivé pour garder l'historique.
 */
public class UtilisateurPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient UtilisateurController controller;
    private final UtilisateurTableModel modele = new UtilisateurTableModel();
    private final JTable table = new JTable(modele);
    private final JTextField login = new JTextField(20);
    private final JTextField nomComplet = new JTextField(20);
    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final JPasswordField motDePasse = new JPasswordField(20);
    private final JCheckBox actif = new JCheckBox("Compte actif", true);
    private final JLabel aideMotDePasse = new JLabel("Obligatoire (8 caractères min., lettres et chiffres)");
    private final JButton nouveau = new JButton("Nouveau");
    private final JButton enregistrer = Ui.bouton("Enregistrer");
    private final JButton basculer = new JButton("Désactiver");
    private final JLabel message = Ui.message();
    private Long idSelectionne;      // null = création

    public UtilisateurPanel(UtilisateurController controller, UtilisateurDetailsDto connecte) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 18));
        setBackground(Ui.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(Ui.titre("Utilisateurs"));
        JLabel sousTitre = new JLabel("Comptes de l'équipe, rôles et accès à l'application");
        sousTitre.setForeground(Charte.TEXTE_DOUX);
        titres.add(sousTitre);
        add(titres, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                remplirFormulaire(modele.getLigne(table.convertRowIndexToModel(table.getSelectedRow())));
            }
        });
        table.setAutoCreateRowSorter(true);
        Ui.largeurs(table, 50, 140, 200, 130, 70);
        role.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur, int index,
                                                          boolean selection, boolean focus) {
                return super.getListCellRendererComponent(liste, valeur instanceof Role r ? r.libelle() : valeur,
                        index, selection, focus);
            }
        });
        PanneauCarte liste = new PanneauCarte(new BorderLayout(0, 12));
        liste.add(sousTitre("Comptes", "Cliquez sur une ligne pour la modifier"), BorderLayout.NORTH);
        liste.add(new JScrollPane(table), BorderLayout.CENTER);

        PanneauCarte carteFormulaire = new PanneauCarte(new BorderLayout(0, 14));
        carteFormulaire.setPreferredSize(new Dimension(360, 0));
        carteFormulaire.add(sousTitre("Compte", "Créer un compte ou modifier la sélection"), BorderLayout.NORTH);
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;
        ligne(formulaire, g, "Login *", login);
        ligne(formulaire, g, "Nom complet *", nomComplet);
        ligne(formulaire, g, "Rôle *", role);
        ligne(formulaire, g, "Mot de passe", motDePasse);
        aideMotDePasse.setFont(Charte.police(java.awt.Font.PLAIN, 12));
        aideMotDePasse.setForeground(Charte.TEXTE_DOUX);
        g.insets = new Insets(0, 0, 10, 0);
        formulaire.add(aideMotDePasse, g);
        actif.setOpaque(false);
        formulaire.add(actif, g);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        boutons.setOpaque(false);
        boutons.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));       // aligné sur les champs
        nouveau.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
        basculer.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
        boutons.add(enregistrer);
        boutons.add(nouveau);
        boutons.add(basculer);
        g.insets = new Insets(6, 0, 8, 0);
        formulaire.add(boutons, g);
        formulaire.add(message, g);
        g.weighty = 1;
        formulaire.add(new JPanel() { { setOpaque(false); } }, g);
        carteFormulaire.add(Ui.defilant(formulaire), BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(16, 0));
        centre.setOpaque(false);
        centre.add(liste, BorderLayout.CENTER);
        centre.add(carteFormulaire, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);

        nouveau.addActionListener(e -> viderFormulaire());
        enregistrer.addActionListener(e -> enregistrer());
        basculer.addActionListener(e -> basculerStatut());
        viderFormulaire();
    }

    public void recharger() {
        Ui.executer(null, message, controller::lister, modele::remplacer);
    }

    private void enregistrer() {
        String l = login.getText();
        String n = nomComplet.getText();
        Role r = (Role) role.getSelectedItem();
        char[] mdp = motDePasse.getPassword();
        boolean a = actif.isSelected();
        Long id = idSelectionne;
        Ui.executer(enregistrer, message,
                () -> id == null ? controller.creer(l, mdp, n, r) : controller.modifier(id, l, n, r, a, mdp),
                u -> {
                    Ui.afficherSucces(message, id == null
                            ? "Compte « " + u.login() + " » créé (" + u.role().libelle() + ")."
                            : "Compte « " + u.login() + " » enregistré.");
                    viderFormulaire();
                    recharger();
                });
    }

    private void basculerStatut() {
        if (idSelectionne == null) {
            return;
        }
        long id = idSelectionne;
        boolean nouvelEtat = !actif.isSelected();
        Ui.executer(basculer, message, () -> controller.changerStatut(id, nouvelEtat), u -> {
            Ui.afficherSucces(message, "Compte « " + u.login() + " » " + (u.actif() ? "activé." : "désactivé."));
            viderFormulaire();
            recharger();
        });
    }

    private void remplirFormulaire(UtilisateurDetailsDto u) {
        idSelectionne = u.id();
        login.setText(u.login());
        nomComplet.setText(u.nomComplet());
        role.setSelectedItem(u.role());
        actif.setSelected(u.actif());
        motDePasse.setText("");
        aideMotDePasse.setText("Laisser vide pour conserver le mot de passe actuel");
        basculer.setEnabled(true);
        basculer.setText(u.actif() ? "Désactiver" : "Activer");
    }

    private void viderFormulaire() {
        idSelectionne = null;
        table.clearSelection();
        login.setText("");
        nomComplet.setText("");
        role.setSelectedItem(Role.SECRETAIRE);
        motDePasse.setText("");
        actif.setSelected(true);
        actif.setEnabled(false);          // un nouveau compte est toujours actif
        aideMotDePasse.setText("Obligatoire (8 caractères min., lettres et chiffres)");
        basculer.setEnabled(false);
        basculer.setText("Désactiver");
    }

    /** Libellé au-dessus du champ, comme dans les formulaires web. */
    private static void ligne(JPanel p, GridBagConstraints g, String libelle, java.awt.Component champ) {
        JLabel l = new JLabel(libelle);
        l.setFont(Charte.police(java.awt.Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        g.insets = new Insets(0, 0, 6, 0);
        p.add(l, g);
        g.insets = new Insets(0, 0, 14, 0);
        p.add(champ, g);
    }

    private static JPanel sousTitre(String titre, String detail) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 2));
        p.setOpaque(false);
        JLabel t = new JLabel(titre);
        t.setFont(Charte.gras(16));
        JLabel d = new JLabel(detail);
        d.setFont(Charte.police(java.awt.Font.PLAIN, 12));
        d.setForeground(Charte.TEXTE_DOUX);
        p.add(t);
        p.add(d);
        return p;
    }
}
