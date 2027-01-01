package ma.emsi.cabinet.view.consultation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import ma.emsi.cabinet.controller.consultation.ConsultationController;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.consultation.ConsultationTables;
import ma.emsi.cabinet.view.model.consultation.LignesTableModel;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Onglet « Catalogue des actes » (BF-22) : liste, création, modification du tarif, activation.
 * Pas de suppression : un acte déjà utilisé reste dans l'historique, on le désactive.
 */
class CatalogueActesView extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient ConsultationController controller;
    private final transient Runnable apresModification;
    private final LignesTableModel<ActeDto> modele = ConsultationTables.catalogue();
    private final JTable table = new JTable(modele);
    private final JTextField libelle = new JTextField(24);
    private final JTextField categorie = new JTextField(24);
    private final JTextField tarif = new JTextField(10);
    private final JCheckBox localise = new JCheckBox("Une dent doit être précisée");
    private final JButton nouveau = new JButton("Nouveau");
    private final JButton enregistrer = Ui.bouton("Enregistrer l'acte");
    private final JButton basculer = new JButton("Désactiver");
    private final JLabel aideTarif = new JLabel(" ");
    private final JLabel message = Ui.message();
    private final transient Erreurs erreurs = new Erreurs(message)
            .champ("libelle", libelle).champ("categorie", categorie).champ("prix", tarif);
    private ActeDto selection;                 // null = création

    /** @param apresModification rechargement de la liste des actes de l'onglet Consultations */
    CatalogueActesView(ConsultationController controller, Runnable apresModification) {
        this.controller = controller;
        this.apresModification = apresModification;
        setLayout(new BorderLayout());
        setOpaque(false);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(32);
        ConsultationTables.largeurs(table, 200, 100, 115, 105, 65);
        Ui.aDroite(table, 2);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                remplir(modele.getLigne(table.convertRowIndexToModel(table.getSelectedRow())));
            }
        });

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        formulaire.setBorder(BorderFactory.createTitledBorder("Acte du catalogue"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.WEST;
        ligne(formulaire, g, 0, "Libellé *", libelle);
        ligne(formulaire, g, 1, "Catégorie", categorie);
        ligne(formulaire, g, 2, "Tarif (DH) *", tarif);
        g.gridx = 1;
        g.gridy = 3;
        formulaire.add(localise, g);
        g.gridy = 4;
        aideTarif.setForeground(java.awt.Color.GRAY);
        formulaire.add(aideTarif, g);
        JPanel boutons = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 4));
        boutons.setBorder(BorderFactory.createEmptyBorder(0, -6, 0, 0));
        boutons.setOpaque(false);
        boutons.add(nouveau);
        boutons.add(enregistrer);
        boutons.add(basculer);
        g.gridy = 5;
        g.fill = GridBagConstraints.HORIZONTAL;
        formulaire.add(boutons, g);
        g.fill = GridBagConstraints.NONE;
        g.gridy = 6;
        g.weighty = 1;
        g.anchor = GridBagConstraints.NORTHWEST;
        formulaire.add(message, g);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), formulaire);
        split.setResizeWeight(0.6);
        split.setBorder(null);
        split.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                split.setDividerLocation(0.58);
            }
        });
        add(split, BorderLayout.CENTER);

        nouveau.addActionListener(e -> vider());
        enregistrer.addActionListener(e -> enregistrer());
        basculer.addActionListener(e -> basculer());
        vider();
    }

    void recharger() {
        erreurs.executer(null, controller::catalogue, modele::remplacer);
    }

    private void enregistrer() {
        BigDecimal prix;
        try {
            prix = new BigDecimal(tarif.getText().trim().replace(',', '.').replace(" ", ""));
        } catch (NumberFormatException ex) {
            erreurs.erreurSaisie("prix", "Le tarif doit être un nombre (ex : 450 ou 450,50)");
            return;
        }
        Long id = selection == null ? null : selection.id();
        boolean actif = selection == null || selection.actif();
        String l = libelle.getText();
        String c = categorie.getText();
        boolean loc = localise.isSelected();
        erreurs.executer(enregistrer, () -> controller.enregistrerActe(id, l, c, prix, loc, actif), a -> {
            vider();
            erreurs.succes("Acte « " + a.libelle() + " » enregistré.");
            recharger();
            apresModification.run();
        });
    }

    private void basculer() {
        if (selection == null) {
            return;
        }
        long id = selection.id();
        boolean nouvelEtat = !selection.actif();
        erreurs.executer(basculer, () -> controller.changerActivationActe(id, nouvelEtat), a -> {
            vider();
            erreurs.succes("Acte « " + a.libelle() + " » " + (a.actif() ? "réactivé." : "désactivé."));
            recharger();
            apresModification.run();
        });
    }

    private void remplir(ActeDto a) {
        erreurs.effacer();
        selection = a;
        libelle.setText(a.libelle());
        categorie.setText(a.categorie() == null ? "" : a.categorie());
        tarif.setText(a.prixBase().toPlainString());
        localise.setSelected(a.localise());
        aideTarif.setText("Changer le tarif ne modifie pas les consultations déjà enregistrées.");
        basculer.setEnabled(true);
        basculer.setText(a.actif() ? "Désactiver" : "Réactiver");
    }

    private void vider() {
        selection = null;
        table.clearSelection();
        libelle.setText("");
        categorie.setText("");
        tarif.setText("");
        localise.setSelected(false);
        aideTarif.setText(" ");
        basculer.setEnabled(false);
        basculer.setText("Désactiver");
        erreurs.effacer();
    }

    private static void ligne(JPanel p, GridBagConstraints g, int y, String texte, java.awt.Component champ) {
        g.gridx = 0;
        g.gridy = y;
        p.add(new JLabel(texte), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;              // le champ suit la largeur du formulaire
        p.add(champ, g);
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
    }
}
