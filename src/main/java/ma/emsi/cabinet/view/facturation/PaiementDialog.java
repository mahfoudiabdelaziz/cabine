package ma.emsi.cabinet.view.facturation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import ma.emsi.cabinet.controller.facturation.FacturationController;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.view.Ui;

/** Encaissement d'un acompte ou du solde d'une facture. Le reste dû est proposé par défaut. */
public class PaiementDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public PaiementDialog(Window parent, FacturationController controller, FactureDetailsDto facture,
                          Consumer<FactureDetailsDto> apres) {
        super(parent, "Encaisser un paiement", ModalityType.APPLICATION_MODAL);
        JTextField montant = new JTextField(facture.resteDu().toPlainString().replace('.', ','), 12);
        JComboBox<ModePaiement> mode = new JComboBox<>(ModePaiement.values());
        JLabel message = Ui.message();
        JButton encaisser = Ui.bouton("Encaisser");
        JButton annuler = new JButton("Annuler");

        JPanel infos = new JPanel(new GridLayout(0, 2, 8, 6));
        infos.setOpaque(false);
        infos.add(new JLabel("Facture"));
        infos.add(new JLabel(facture.numero()));
        infos.add(new JLabel("Patient"));
        infos.add(new JLabel(facture.nomPatient()));
        infos.add(new JLabel("Total"));
        infos.add(new JLabel(Montants.formater(facture.montantTotal())));
        infos.add(new JLabel("Déjà payé"));
        infos.add(new JLabel(Montants.formater(facture.montantPaye())));
        infos.add(new JLabel("Reste dû"));
        JLabel reste = new JLabel(Montants.formater(facture.resteDu()));
        reste.setFont(reste.getFont().deriveFont(java.awt.Font.BOLD));
        infos.add(reste);
        infos.add(new JLabel("Montant encaissé (DH) *"));
        infos.add(montant);
        infos.add(new JLabel("Mode de paiement *"));
        infos.add(mode);

        encaisser.addActionListener(e -> {
            String saisie = montant.getText();
            ModePaiement choisi = (ModePaiement) mode.getSelectedItem();
            Ui.executer(encaisser, message, () -> controller.encaisser(facture.id(), Montants.lire(saisie), choisi),
                    resultat -> {
                        dispose();
                        apres.accept(resultat);
                    });
        });
        annuler.addActionListener(e -> dispose());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.setOpaque(false);
        boutons.add(annuler);
        boutons.add(encaisser);
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setBackground(Ui.FOND);
        Ui.marge(contenu, 16);
        contenu.add(infos, BorderLayout.NORTH);
        contenu.add(message, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);
        setContentPane(contenu);
        getRootPane().setDefaultButton(encaisser);
        Ui.ajuster(this, 520, 0);
    }
}
