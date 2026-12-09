package ma.emsi.cabinet.view.facturation;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.print.PrinterException;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.view.Ui;

/**
 * Aperçu de la facture. « Imprimer / PDF » ouvre la boîte d'impression du système :
 * sous Windows, l'imprimante « Microsoft Print to PDF » produit le PDF.
 */
public class FactureApercuDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public FactureApercuDialog(Window parent, FactureDetailsDto facture) {
        super(parent, "Facture " + facture.numero(), ModalityType.APPLICATION_MODAL);
        JEditorPane page = new JEditorPane("text/html", FactureHtml.rendre(facture));
        page.setEditable(false);
        page.setCaretPosition(0);
        JButton imprimer = Ui.bouton("Imprimer / PDF");
        JButton fermer = new JButton("Fermer");
        imprimer.addActionListener(e -> {
            try {
                page.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Impression impossible : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        });
        fermer.addActionListener(e -> dispose());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.add(fermer);
        boutons.add(imprimer);
        setLayout(new BorderLayout());
        add(new JScrollPane(page), BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        setSize(new Dimension(680, 780));
        setLocationRelativeTo(parent);
    }
}
