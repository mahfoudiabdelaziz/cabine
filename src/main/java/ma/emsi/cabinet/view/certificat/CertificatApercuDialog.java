package ma.emsi.cabinet.view.certificat;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.print.PrinterException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.EnteteCabinetDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;

/**
 * Aperçu du certificat sur une page blanche. « Imprimer / PDF » ouvre la boîte d'impression du système :
 * sous Windows, l'imprimante « Microsoft Print to PDF » produit le PDF. Un certificat annulé ne s'imprime pas.
 */
public class CertificatApercuDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public CertificatApercuDialog(Window parent, CertificatDto certificat, EnteteCabinetDto cabinet) {
        super(parent, "Certificat " + certificat.numero(), ModalityType.APPLICATION_MODAL);
        JEditorPane page = new JEditorPane("text/html", CertificatHtml.rendre(certificat, cabinet));
        page.setEditable(false);
        page.setCaretPosition(0);
        page.setOpaque(true);
        page.setBackground(Charte.SURFACE);
        page.setBorder(BorderFactory.createEmptyBorder());

        // la page blanche posée sur le fond gris de l'application, comme une feuille
        JPanel feuille = new PanneauDefilant();           // suit la largeur de la fenêtre : le texte passe à la ligne
        feuille.setLayout(new BorderLayout());
        feuille.setBackground(Charte.FOND);
        feuille.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JPanel bord = new JPanel(new BorderLayout());
        bord.setBorder(BorderFactory.createLineBorder(Charte.BORDURE));
        bord.add(page);
        feuille.add(bord);
        JScrollPane defilement = new JScrollPane(feuille);
        defilement.setBorder(null);

        JButton imprimer = Ui.bouton("Imprimer / PDF");
        imprimer.setIcon(Theme.symbol(Symbol.CERTIFICATE, 17, Charte.TEXTE_INVERSE));
        JButton fermer = Ui.boutonSecondaire("Fermer");
        if (certificat.annule()) {
            imprimer.setEnabled(false);
            imprimer.setToolTipText("Un certificat annulé ne peut pas être imprimé.");
        }
        imprimer.addActionListener(e -> {
            try {
                page.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Impression impossible : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        });
        fermer.addActionListener(e -> dispose());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setBackground(Charte.SURFACE);
        boutons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE));
        boutons.add(fermer);
        boutons.add(imprimer);

        setLayout(new BorderLayout());
        add(defilement, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(certificat.annule() ? fermer : imprimer);
        setSize(new Dimension(760, 860));
        setLocationRelativeTo(parent);
    }
}
