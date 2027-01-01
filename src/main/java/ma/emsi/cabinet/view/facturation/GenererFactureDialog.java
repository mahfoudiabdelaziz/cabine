package ma.emsi.cabinet.view.facturation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.dto.response.facturation.ConsultationAFacturerDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.view.Ui;

/** Choix de la consultation clôturée à facturer ; celle de la notification ouverte est déjà choisie. */
public class GenererFactureDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public GenererFactureDialog(Window parent, FacturationController controller,
                                List<ConsultationAFacturerDto> consultations, Long idPreselection,
                                Consumer<FactureDetailsDto> apres) {
        super(parent, "Générer une facture", ModalityType.APPLICATION_MODAL);
        JComboBox<ConsultationAFacturerDto> choix = new JComboBox<>();
        for (ConsultationAFacturerDto c : consultations) {
            choix.addItem(c);
            if (idPreselection != null && c.idConsultation() == idPreselection) {
                choix.setSelectedItem(c);
            }
        }
        JLabel message = Ui.message();
        JButton generer = Ui.bouton("Générer la facture");
        JButton annuler = new JButton("Annuler");
        if (consultations.isEmpty()) {
            message.setText("Aucune consultation clôturée à facturer.");
            generer.setEnabled(false);
        }
        generer.addActionListener(e -> {
            ConsultationAFacturerDto c = (ConsultationAFacturerDto) choix.getSelectedItem();
            long id = c == null ? 0 : c.idConsultation();
            Ui.executer(generer, message, () -> controller.generer(id), facture -> {
                dispose();
                apres.accept(facture);
            });
        });
        annuler.addActionListener(e -> dispose());

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setBackground(Ui.FOND);
        Ui.marge(contenu, 16);
        JPanel haut = new JPanel(new BorderLayout(8, 0));
        haut.setOpaque(false);
        haut.add(new JLabel("Consultation clôturée :"), BorderLayout.WEST);
        haut.add(choix, BorderLayout.CENTER);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.setOpaque(false);
        boutons.add(annuler);
        boutons.add(generer);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(message, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);
        setContentPane(contenu);
        getRootPane().setDefaultButton(generer);
        setSize(680, 190);
        setLocationRelativeTo(parent);
    }
}
