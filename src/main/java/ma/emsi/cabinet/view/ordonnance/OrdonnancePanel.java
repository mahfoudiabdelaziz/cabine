package ma.emsi.cabinet.view.ordonnance;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import ma.emsi.cabinet.controller.ordonnance.OrdonnanceController;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.ordonnance.OrdonnanceTableModel;

/**
 * Écran « Ordonnances » du médecin : ses ordonnances, création d'une ordonnance pour une consultation,
 * aperçu et impression. Les accès à la base se font en arrière-plan ({@link Ui#executer}).
 */
public class OrdonnancePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient OrdonnanceController controller;
    private final OrdonnanceTableModel modele = new OrdonnanceTableModel();
    private final JTable table = new JTable(modele);
    private final JButton nouvelle = Ui.bouton("Nouvelle ordonnance");
    private final JButton apercu = new JButton("Aperçu / imprimer");
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel message = Ui.message();

    /** Données chargées en arrière-plan avant d'ouvrir le formulaire. */
    private record DonneesFormulaire(List<ConsultationOptionDto> consultations, List<MedicamentDto> medicaments,
                                     EnteteCabinetDto entete) {
    }

    public OrdonnancePanel(OrdonnanceController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 12));
        setBackground(Ui.FOND);
        Ui.marge(this, 24);
        add(Ui.titre("Ordonnances"), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        Ui.largeurs(table, 210, 110, 260, 120, 120);
        table.getSelectionModel().addListSelectionListener(e -> apercu.setEnabled(table.getSelectedRow() >= 0));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        boutons.setOpaque(false);
        boutons.add(nouvelle);
        boutons.add(apercu);
        boutons.add(actualiser);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(boutons, BorderLayout.NORTH);
        bas.add(message, BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);

        apercu.setEnabled(false);
        nouvelle.addActionListener(e -> ouvrirFormulaire());
        apercu.addActionListener(e -> ouvrirApercu());
        actualiser.addActionListener(e -> recharger());
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        Ui.executer(actualiser, message, controller::lister, modele::remplacer);
    }

    private void ouvrirFormulaire() {
        Ui.executer(nouvelle, message,
                () -> new DonneesFormulaire(controller.consultations(), controller.medicaments(), controller.entete()),
                donnees -> new OrdonnanceFormDialog(SwingUtilities.getWindowAncestor(this), controller,
                        donnees.consultations(), donnees.medicaments(), ordonnance -> {
                            Ui.afficherSucces(message, "Ordonnance " + ordonnance.numero() + " émise pour "
                                    + ordonnance.nomPatient() + ".");
                            recharger();
                            new OrdonnanceApercuDialog(SwingUtilities.getWindowAncestor(this), ordonnance,
                                    donnees.entete()).setVisible(true);
                        }).setVisible(true));
    }

    private void ouvrirApercu() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            return;
        }
        OrdonnanceDetailsDto ordonnance = modele.getLigne(table.convertRowIndexToModel(ligne));
        Ui.executer(apercu, message, controller::entete, entete ->
                new OrdonnanceApercuDialog(SwingUtilities.getWindowAncestor(this), ordonnance, entete).setVisible(true));
    }
}
