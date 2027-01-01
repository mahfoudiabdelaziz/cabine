package ma.emsi.cabinet.view.ordonnance;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import ma.emsi.cabinet.controller.ordonnance.OrdonnanceController;
import ma.emsi.cabinet.dto.response.ordonnance.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.ordonnance.MedicamentDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.ordonnance.LigneOrdonnanceTableModel;
import ma.emsi.cabinet.view.model.ordonnance.LigneOrdonnanceTableModel.LigneSaisie;

/**
 * Formulaire « Nouvelle ordonnance » : choix de la consultation, ajout des médicaments, remarques.
 * Les règles (consultation existante, lignes valides...) sont vérifiées par le service ; ses messages
 * d'erreur s'affichent en bas du formulaire.
 */
public class OrdonnanceFormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient OrdonnanceController controller;
    private final transient Consumer<OrdonnanceDetailsDto> apresEmission;
    private final JComboBox<ConsultationOptionDto> consultation = new JComboBox<>();
    private final JComboBox<MedicamentDto> medicament = new JComboBox<>();
    private final JTextField posologie = new JTextField("1 comprimé 3 fois par jour", 26);
    private final JSpinner duree = new JSpinner(new SpinnerNumberModel(7, 1, 365, 1));
    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final LigneOrdonnanceTableModel lignes = new LigneOrdonnanceTableModel();
    private final JTable tableLignes = new JTable(lignes);
    private final JTextArea remarques = new JTextArea(3, 40);
    private final JButton emettre = Ui.bouton("Émettre l'ordonnance");
    private final JLabel message = Ui.message();

    public OrdonnanceFormDialog(Window parent, OrdonnanceController controller, List<ConsultationOptionDto> consultations,
                                List<MedicamentDto> medicaments, Consumer<OrdonnanceDetailsDto> apresEmission) {
        super(parent, "Nouvelle ordonnance", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.apresEmission = apresEmission;
        consultations.forEach(consultation::addItem);
        medicaments.forEach(medicament::addItem);

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setBackground(Ui.FOND);
        Ui.marge(contenu, 16);
        contenu.add(construireEntete(), BorderLayout.NORTH);
        contenu.add(construireLignes(), BorderLayout.CENTER);
        contenu.add(construireBas(), BorderLayout.SOUTH);
        setContentPane(contenu);
        tableLignes.setPreferredScrollableViewportSize(new Dimension(0, 150));
        Ui.ajuster(this, 860, 610);
    }

    private JComponent construireEntete() {
        JPanel entete = new JPanel(new GridBagLayout());
        entete.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        g.gridy = 0;
        entete.add(new JLabel("Consultation *"), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        entete.add(consultation, g);
        if (consultation.getItemCount() == 0) {
            g.gridy = 1;
            JLabel aucune = new JLabel("Aucune consultation pour ce médecin : l'ordonnance ne peut pas être émise.");
            aucune.setForeground(Ui.ERREUR);
            entete.add(aucune, g);
        }
        return entete;
    }

    private JComponent construireLignes() {
        // deux lignes : médicament, durée et quantité ; puis la posologie et le bouton
        JButton ajouter = new JButton("Ajouter");
        ajouter.addActionListener(e -> ajouterLigne());
        JPanel saisie = new JPanel(new GridBagLayout());
        saisie.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = 0;
        saisie.add(new JLabel("Médicament"), g);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        saisie.add(medicament, g);
        g.fill = GridBagConstraints.NONE;
        g.weightx = 0;
        saisie.add(new JLabel("Jours"), g);
        saisie.add(duree, g);
        saisie.add(new JLabel("Qté"), g);
        saisie.add(quantite, g);
        g.gridy = 1;
        saisie.add(new JLabel("Posologie"), g);
        g.fill = GridBagConstraints.HORIZONTAL;
        saisie.add(posologie, g);
        g.gridwidth = 4;
        saisie.add(ajouter, g);

        tableLignes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableLignes.setFillsViewportHeight(true);
        Ui.largeurs(tableLignes, 240, 280, 110, 90);
        JButton retirer = new JButton("Retirer la ligne");
        retirer.addActionListener(e -> {
            int ligne = tableLignes.getSelectedRow();
            if (ligne >= 0) {
                lignes.retirer(tableLignes.convertRowIndexToModel(ligne));
            }
        });
        JPanel actionsLignes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actionsLignes.setOpaque(false);
        actionsLignes.add(retirer);

        JPanel bloc = new JPanel(new BorderLayout(0, 6));
        bloc.setOpaque(false);
        bloc.setBorder(BorderFactory.createTitledBorder("Médicaments prescrits *"));
        bloc.add(saisie, BorderLayout.NORTH);
        bloc.add(new JScrollPane(tableLignes), BorderLayout.CENTER);
        bloc.add(actionsLignes, BorderLayout.SOUTH);
        return bloc;
    }

    private JComponent construireBas() {
        remarques.setLineWrap(true);
        remarques.setWrapStyleWord(true);
        JPanel blocRemarques = new JPanel(new BorderLayout());
        blocRemarques.setOpaque(false);
        blocRemarques.setBorder(BorderFactory.createTitledBorder("Remarques (facultatif)"));
        blocRemarques.add(new JScrollPane(remarques), BorderLayout.CENTER);

        JButton annuler = new JButton("Annuler");
        annuler.addActionListener(e -> dispose());
        emettre.addActionListener(e -> emettre());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.setOpaque(false);
        boutons.add(annuler);
        boutons.add(emettre);

        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setOpaque(false);
        bas.add(blocRemarques, BorderLayout.NORTH);
        bas.add(message, BorderLayout.CENTER);
        bas.add(boutons, BorderLayout.SOUTH);
        return bas;
    }

    private void ajouterLigne() {
        MedicamentDto choisi = (MedicamentDto) medicament.getSelectedItem();
        if (choisi == null) {
            return;
        }
        lignes.ajouter(new LigneSaisie(choisi, posologie.getText(), (Integer) duree.getValue(),
                (Integer) quantite.getValue()));
        message.setText(" ");
    }

    private void emettre() {
        ConsultationOptionDto choisie = (ConsultationOptionDto) consultation.getSelectedItem();
        long idConsultation = choisie == null ? 0 : choisie.idConsultation();
        String texteRemarques = remarques.getText();
        var requetes = lignes.versRequetes();
        Ui.executer(emettre, message, () -> controller.emettre(idConsultation, texteRemarques, requetes), ordonnance -> {
            dispose();
            apresEmission.accept(ordonnance);
        });
    }
}
