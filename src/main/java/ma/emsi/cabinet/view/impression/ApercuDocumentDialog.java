package ma.emsi.cabinet.view.impression;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.DialogTypeSelection;
import javax.print.attribute.standard.JobName;
import javax.print.attribute.standard.MediaPrintableArea;
import javax.print.attribute.standard.MediaSizeName;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.filechooser.FileNameExtensionFilter;

import ma.emsi.cabinet.util.PdfImages;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;

/**
 * Aperçu d'un document (facture, ordonnance, certificat) sur une page blanche, avec deux sorties :
 * « Imprimer » (boîte d'impression du système) et « Enregistrer en PDF » (fichier A4, sans imprimante).
 */
public class ApercuDocumentDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final double POINTS_PAR_MM = 72 / 25.4;
    private static final int MARGE_MM = 15;
    private static final int DPI_PDF = 200;

    private final JEditorPane page;
    private final JLabel message = Ui.message();
    private final JButton imprimer = Ui.bouton("Imprimer");
    private final JButton pdf = Ui.boutonSecondaire("Enregistrer en PDF");
    private final JButton fermer = Ui.boutonSecondaire("Fermer");
    private final String nomFichier;

    /** @param nomFichier numéro du document, utilisé pour le travail d'impression et le fichier PDF */
    public ApercuDocumentDialog(Window parent, String titre, String nomFichier, String html) {
        super(parent, titre, ModalityType.APPLICATION_MODAL);
        this.nomFichier = nomFichier;
        page = new JEditorPane("text/html", html);
        page.setEditable(false);
        page.setCaretPosition(0);
        page.setOpaque(true);
        page.setBackground(Charte.SURFACE);
        page.setBorder(BorderFactory.createEmptyBorder());

        JPanel feuille = new PanneauDefilant();                  // suit la largeur de la fenêtre
        feuille.setLayout(new BorderLayout());
        feuille.setBackground(Charte.FOND);
        feuille.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JPanel bord = new JPanel(new BorderLayout());
        bord.setBorder(BorderFactory.createLineBorder(Charte.BORDURE));
        bord.add(page);
        feuille.add(bord);
        JScrollPane defilement = new JScrollPane(feuille);
        defilement.setBorder(null);

        imprimer.setIcon(Theme.symbol(Symbol.PRINT, 17, Charte.TEXTE_INVERSE));
        pdf.setIcon(Theme.symbol(Symbol.SAVE, 17, Charte.PRIMAIRE));
        imprimer.addActionListener(e -> imprimer());
        pdf.addActionListener(e -> choisirPdf());
        fermer.addActionListener(e -> dispose());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setOpaque(false);
        boutons.add(fermer);
        boutons.add(pdf);
        boutons.add(imprimer);
        JPanel bas = new JPanel(new BorderLayout(12, 0));
        bas.setBackground(Charte.SURFACE);
        bas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(0, 24, 0, 14)));
        bas.add(message, BorderLayout.CENTER);
        bas.add(boutons, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(defilement, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(imprimer);
        defilement.setPreferredSize(new Dimension(780, 760));
        Ui.ajuster(this, 780, 820);
    }

    /** Document à consulter seulement, par exemple un certificat annulé. */
    protected void interdireImpression(String raison) {
        for (JButton bouton : List.of(imprimer, pdf)) {
            bouton.setEnabled(false);
            bouton.setToolTipText(raison);
        }
        getRootPane().setDefaultButton(fermer);
    }

    private void imprimer() {
        PrintRequestAttributeSet reglages = new HashPrintRequestAttributeSet();
        reglages.add(DialogTypeSelection.NATIVE);                // boîte d'impression de Windows, sinon celle de Java
        reglages.add(new JobName(nomFichier, Locale.getDefault()));
        reglages.add(MediaSizeName.ISO_A4);
        reglages.add(new MediaPrintableArea(MARGE_MM, MARGE_MM, 210 - 2 * MARGE_MM, 297 - 2 * MARGE_MM,
                MediaPrintableArea.MM));
        try {
            if (page.print(null, null, true, null, reglages, true)) {
                Ui.afficherSucces(message, "Document envoyé à l'imprimante.");
            }
        } catch (PrinterException e) {
            Ui.afficherErreur(message, new ma.emsi.cabinet.exception.CabinetException(
                    "Impression impossible. Utilisez « Enregistrer en PDF ».", e));
        }
    }

    private void choisirPdf() {
        JFileChooser choix = new JFileChooser();
        choix.setDialogTitle("Enregistrer en PDF");
        choix.setFileFilter(new FileNameExtensionFilter("Document PDF", "pdf"));
        choix.setSelectedFile(new File(choix.getCurrentDirectory(), nomFichier + ".pdf"));
        if (choix.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File choisi = choix.getSelectedFile();
        File fichier = choisi.getName().toLowerCase(Locale.ROOT).endsWith(".pdf") ? choisi
                : new File(choisi.getParentFile(), choisi.getName() + ".pdf");
        try {
            PdfImages.ecrire(fichier.toPath(), pages(page));
            Ui.afficherSucces(message, "PDF enregistré : " + fichier.getName());
            ouvrir(fichier);
        } catch (IOException | PrinterException e) {
            Ui.afficherErreur(message, new ma.emsi.cabinet.exception.CabinetException(
                    "Enregistrement impossible : " + e.getMessage(), e));
        }
    }

    private static void ouvrir(File fichier) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(fichier);
            }
        } catch (IOException e) {
            // aucun lecteur PDF sur ce poste : le fichier est tout de même enregistré
        }
    }

    /** Pages A4 du document, dans la même mise en page que l'impression. */
    static List<BufferedImage> pages(JEditorPane page) throws PrinterException {
        Paper a4 = new Paper();
        double marge = MARGE_MM * POINTS_PAR_MM;
        a4.setSize(PdfImages.LARGEUR_A4, PdfImages.HAUTEUR_A4);
        a4.setImageableArea(marge, marge, PdfImages.LARGEUR_A4 - 2 * marge, PdfImages.HAUTEUR_A4 - 2 * marge);
        PageFormat format = new PageFormat();
        format.setPaper(a4);
        Printable document = page.getPrintable(null, null);
        double echelle = DPI_PDF / 72.0;
        List<BufferedImage> images = new ArrayList<>();
        for (int i = 0; ; i++) {
            BufferedImage image = new BufferedImage((int) Math.round(PdfImages.LARGEUR_A4 * echelle),
                    (int) Math.round(PdfImages.HAUTEUR_A4 * echelle), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.scale(echelle, echelle);
            int resultat = document.print(g, format, i);
            g.dispose();
            if (resultat == Printable.NO_SUCH_PAGE) {
                return images;
            }
            images.add(image);
        }
    }
}
