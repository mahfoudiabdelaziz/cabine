package ma.emsi.cabinet.view.ordonnance;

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
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.view.Ui;

/**
 * Aperçu de l'ordonnance avant impression. « Imprimer » ouvre la boîte d'impression du système :
 * sous Windows, l'imprimante « Microsoft Print to PDF » permet d'obtenir le PDF.
 */
public class OrdonnanceApercuDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public OrdonnanceApercuDialog(Window parent, OrdonnanceDetailsDto ordonnance) {
        super(parent, "Ordonnance " + ordonnance.numero(), ModalityType.APPLICATION_MODAL);
        JEditorPane page = new JEditorPane("text/html", OrdonnanceHtml.rendre(ordonnance));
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
        setSize(new Dimension(640, 760));
        setLocationRelativeTo(parent);
    }
}
