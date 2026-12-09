package ma.emsi.cabinet.view.facturation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.facturation.FactureTableModel;
import ma.emsi.cabinet.view.model.facturation.SituationTableModel;

/**
 * Écran « Facturation » : factures (générer, encaisser, aperçu / PDF, supprimer) et situation financière
 * des patients. Les accès à la base se font en arrière-plan ({@link Ui#executer}) et passent par le contrôleur.
 */
public class FacturationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient FacturationController controller;
    private final FactureTableModel factures = new FactureTableModel();
    private final SituationTableModel situations = new SituationTableModel();
    private final JTable tableFactures = new JTable(factures);
    private final JButton generer = Ui.bouton("Générer une facture");
    private final JButton encaisser = new JButton("Encaisser un paiement");
    private final JButton apercu = new JButton("Aperçu / PDF");
    private final JButton supprimer = new JButton("Supprimer");
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel message = Ui.message();

    public FacturationPanel(FacturationController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 12));
        setBackground(Ui.FOND);
        Ui.marge(this, 24);
        add(Ui.titre("Facturation"), BorderLayout.NORTH);

        tableFactures.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableFactures.setFillsViewportHeight(true);
        tableFactures.setAutoCreateRowSorter(true);
        tableFactures.getSelectionModel().addListSelectionListener(e -> majBoutons());
        alignerADroite(tableFactures, 4, 5, 6);
        JTable tableSituations = new JTable(situations);
        tableSituations.setFillsViewportHeight(true);
        tableSituations.setAutoCreateRowSorter(true);
        alignerADroite(tableSituations, 2, 3, 4);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Factures", new JScrollPane(tableFactures));
        onglets.addTab("Situation financière des patients", new JScrollPane(tableSituations));
        add(onglets, BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        boutons.setOpaque(false);
        boutons.add(generer);
        boutons.add(encaisser);
        boutons.add(apercu);
        boutons.add(supprimer);
        boutons.add(actualiser);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(boutons, BorderLayout.NORTH);
        bas.add(message, BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);

        generer.addActionListener(e -> ouvrirGeneration());
        encaisser.addActionListener(e -> avecSelection(this::ouvrirPaiement));
        apercu.addActionListener(e -> avecSelection(f -> Ui.executer(apercu, message, () -> controller.detail(f.id()),
                detail -> new FactureApercuDialog(fenetre(), detail).setVisible(true))));
        supprimer.addActionListener(e -> avecSelection(this::supprimer));
        actualiser.addActionListener(e -> recharger());
        majBoutons();
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        Ui.executer(actualiser, message, () -> new Object[] {controller.factures(), controller.situations()}, donnees -> {
            @SuppressWarnings("unchecked")
            var listeFactures = (java.util.List<FactureDetailsDto>) donnees[0];
            @SuppressWarnings("unchecked")
            var listeSituations = (java.util.List<ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto>) donnees[1];
            factures.remplacer(listeFactures);
            situations.remplacer(listeSituations);
            majBoutons();
        });
    }

    private void ouvrirGeneration() {
        Ui.executer(generer, message, controller::consultationsAFacturer,
                consultations -> new GenererFactureDialog(fenetre(), controller, consultations, facture -> {
                    Ui.afficherSucces(message, "Facture " + facture.numero() + " générée pour " + facture.nomPatient()
                            + " : " + Montants.formater(facture.montantTotal()) + ".");
                    recharger();
                }).setVisible(true));
    }

    private void ouvrirPaiement(FactureDetailsDto facture) {
        if (facture.resteDu().signum() <= 0) {
            message.setText("Cette facture est déjà entièrement payée.");
            return;
        }
        new PaiementDialog(fenetre(), controller, facture, resultat -> {
            Ui.afficherSucces(message, "Paiement enregistré. Reste dû sur " + resultat.numero() + " : "
                    + Montants.formater(resultat.resteDu()) + " (" + resultat.statut() + ").");
            recharger();
        }).setVisible(true);
    }

    private void supprimer(FactureDetailsDto facture) {
        int choix = JOptionPane.showConfirmDialog(this, "Supprimer la facture " + facture.numero() + " ?",
                "Supprimer", JOptionPane.YES_NO_OPTION);
        if (choix == JOptionPane.YES_OPTION) {
            Ui.executer(supprimer, message, () -> {
                controller.supprimer(facture.id());
                return facture;
            }, f -> {
                Ui.afficherSucces(message, "Facture " + f.numero() + " supprimée.");
                recharger();
            });
        }
    }

    private void avecSelection(java.util.function.Consumer<FactureDetailsDto> action) {
        int ligne = tableFactures.getSelectedRow();
        if (ligne < 0) {
            message.setText("Sélectionnez une facture.");
            return;
        }
        action.accept(factures.getLigne(tableFactures.convertRowIndexToModel(ligne)));
    }

    private void majBoutons() {
        boolean selection = tableFactures.getSelectedRow() >= 0;
        encaisser.setEnabled(selection);
        apercu.setEnabled(selection);
        supprimer.setEnabled(selection);
    }

    /** Les montants s'alignent à droite, comme sur une facture. */
    private static void alignerADroite(JTable table, int... colonnes) {
        javax.swing.table.DefaultTableCellRenderer droite = new javax.swing.table.DefaultTableCellRenderer();
        droite.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        for (int colonne : colonnes) {
            table.getColumnModel().getColumn(colonne).setCellRenderer(droite);
        }
    }

    private java.awt.Window fenetre() {
        return SwingUtilities.getWindowAncestor(this);
    }
}
