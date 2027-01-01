package ma.emsi.cabinet.view.facturation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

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
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.facturation.FactureTableModel;
import ma.emsi.cabinet.view.model.facturation.SituationTableModel;
import ma.emsi.cabinet.view.theme.Charte;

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
    private final JTabbedPane onglets = new JTabbedPane();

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
        largeurs(tableFactures, 190, 90, 190, 95, 105, 105, 105, 140);
        tableFactures.getColumnModel().getColumn(7).setCellRenderer(new EtatFacture());
        JTable tableSituations = new JTable(situations);
        tableSituations.setFillsViewportHeight(true);
        tableSituations.setAutoCreateRowSorter(true);
        alignerADroite(tableSituations, 2, 3, 4, 5);
        largeurs(tableSituations, 210, 75, 120, 120, 120, 125, 130);
        tableSituations.getColumnModel().getColumn(SituationTableModel.COLONNE_ETAT).setCellRenderer(new EtatFacture());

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

        generer.addActionListener(e -> ouvrirGeneration(null));
        encaisser.addActionListener(e -> avecSelection(this::ouvrirPaiement));
        apercu.addActionListener(e -> avecSelection(this::ouvrirApercu));
        supprimer.addActionListener(e -> avecSelection(this::supprimer));
        actualiser.addActionListener(e -> recharger());
        majBoutons();
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        recharger(null, null);
    }

    private record Donnees(List<FactureDetailsDto> factures, List<SituationFinanciereDto> situations) {
    }

    /**
     * @param idFacture facture à sélectionner après le chargement (générée ou réglée à l'instant), ou null
     * @param succes    message affiché une fois la liste à jour, ou null
     */
    private void recharger(Long idFacture, String succes) {
        Ui.executer(actualiser, message, () -> new Donnees(controller.factures(), controller.situations()), donnees -> {
            factures.remplacer(donnees.factures());
            situations.remplacer(donnees.situations());
            if (idFacture != null) {
                selectionner(idFacture);
            }
            majBoutons();
            if (succes != null) {
                Ui.afficherSucces(message, succes);
            }
        });
    }

    private void selectionner(long idFacture) {
        for (int i = 0; i < factures.getRowCount(); i++) {
            if (factures.getLigne(i).id() == idFacture) {
                int ligne = tableFactures.convertRowIndexToView(i);
                tableFactures.setRowSelectionInterval(ligne, ligne);
                tableFactures.scrollRectToVisible(tableFactures.getCellRect(ligne, 0, true));
                return;
            }
        }
    }

    /** Depuis une notification : propose tout de suite la facture de la consultation qui vient d'être clôturée. */
    public void facturer(Long idConsultation) {
        onglets.setSelectedIndex(0);
        ouvrirGeneration(idConsultation);
    }

    private void ouvrirGeneration(Long idPreselection) {
        Ui.executer(generer, message, controller::consultationsAFacturer,
                consultations -> new GenererFactureDialog(fenetre(), controller, consultations, idPreselection, facture ->
                    recharger(facture.id(), "Facture " + facture.numero() + " générée pour " + facture.nomPatient()
                            + " : " + Montants.formater(facture.montantTotal()) + ".")).setVisible(true));
    }

    private void ouvrirApercu(FactureDetailsDto facture) {
        Ui.executer(apercu, message, () -> new Document(controller.detail(facture.id()), controller.entete()),
                d -> new FactureApercuDialog(fenetre(), d.facture(), d.entete()).setVisible(true));
    }

    private record Document(FactureDetailsDto facture, EnteteCabinetDto entete) {
    }

    private void ouvrirPaiement(FactureDetailsDto facture) {
        if (facture.resteDu().signum() <= 0) {
            message.setText("Cette facture est déjà entièrement payée.");
            return;
        }
        new PaiementDialog(fenetre(), controller, facture, resultat ->
            Ui.executer(encaisser, message, controller::caisseDuJour, caisse ->
                recharger(resultat.id(), "Paiement enregistré. Reste dû sur " + resultat.numero() + " : "
                        + Montants.formater(resultat.resteDu()) + ". Caisse du jour : " + Montants.formater(caisse) + ".")))
                .setVisible(true);
    }

    private void supprimer(FactureDetailsDto facture) {
        int choix = JOptionPane.showConfirmDialog(this, "Supprimer la facture " + facture.numero() + " ?",
                "Supprimer", JOptionPane.YES_NO_OPTION);
        if (choix == JOptionPane.YES_OPTION) {
            Ui.executer(supprimer, message, () -> {
                controller.supprimer(facture.id());
                return facture;
            }, f -> recharger(null, "Facture " + f.numero() + " supprimée."));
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

    private static void largeurs(JTable table, int... largeurs) {
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }

    /** Statut en couleur : vert si tout est réglé, orange s'il reste une action, rouge si rien n'est payé. */
    private static final class EtatFacture extends javax.swing.table.DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection,
                                                                boolean focus, int ligne, int colonne) {
            super.getTableCellRendererComponent(table, valeur, selection, focus, ligne, colonne);
            String etat = String.valueOf(valeur);
            setFont(Charte.gras(13));
            setForeground(switch (etat) {
                case "Payée", "À jour" -> Charte.VERT;
                case "Non payée", "Reste à payer" -> Charte.ROUGE;
                default -> Charte.ORANGE;
            });
            return this;
        }
    }

    private java.awt.Window fenetre() {
        return SwingUtilities.getWindowAncestor(this);
    }
}
