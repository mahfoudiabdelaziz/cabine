package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import ma.emsi.cabinet.controller.UtilisateurController;
import ma.emsi.cabinet.dto.response.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.view.model.UtilisateurTableModel;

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
        setLayout(new BorderLayout(0, 12));
        setBackground(Ui.FOND);
        Ui.marge(this, 24);
        add(Ui.titre("Utilisateurs"), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                remplirFormulaire(modele.getLigne(table.convertRowIndexToModel(table.getSelectedRow())));
            }
        });
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        formulaire.setBorder(BorderFactory.createTitledBorder("Compte"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        ligne(formulaire, g, 0, "Login *", login);
        ligne(formulaire, g, 1, "Nom complet *", nomComplet);
        ligne(formulaire, g, 2, "Rôle *", role);
        ligne(formulaire, g, 3, "Mot de passe", motDePasse);
        g.gridx = 1;
        g.gridy = 4;
        formulaire.add(aideMotDePasse, g);
        g.gridy = 5;
        formulaire.add(actif, g);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        boutons.setOpaque(false);
        boutons.add(nouveau);
        boutons.add(enregistrer);
        boutons.add(basculer);
        g.gridy = 6;
        formulaire.add(boutons, g);
        g.gridy = 7;
        formulaire.add(message, g);
        add(formulaire, BorderLayout.SOUTH);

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
                    Ui.afficherSucces(message, "Compte « " + u.login() + " » enregistré.");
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

    private static void ligne(JPanel p, GridBagConstraints g, int y, String libelle, java.awt.Component champ) {
        g.gridx = 0;
        g.gridy = y;
        p.add(new JLabel(libelle), g);
        g.gridx = 1;
        p.add(champ, g);
    }
}
