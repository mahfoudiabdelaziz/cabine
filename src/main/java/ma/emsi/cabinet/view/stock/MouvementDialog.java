package ma.emsi.cabinet.view.stock;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.service.impl.stock.StockServiceImpl;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.theme.Charte;

/** Entrée (livraison, avec lot et péremption) ou sortie (utilisation au cabinet) d'un produit. */
public class MouvementDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, StockServiceImpl.QUANTITE_MAX, 1));
    private final JTextField numeroLot = new JTextField();
    private final JSpinner peremption = Ui.selecteurDate(LocalDate.now().plusYears(1));
    private final JCheckBox sansPeremption = new JCheckBox("Ce produit ne périme pas");
    private final JTextField motif = new JTextField();
    private final JButton enregistrer;
    private final JLabel message = Ui.message();

    public MouvementDialog(Window parent, StockController controller, ProduitStockDto produit, boolean entree,
                           Consumer<ProduitDetailDto> apres) {
        super(parent, (entree ? "Entrée de stock – " : "Sortie de stock – ") + produit.nom(),
                ModalityType.APPLICATION_MODAL);
        enregistrer = Ui.bouton(entree ? "Enregistrer l'entrée" : "Enregistrer la sortie");
        JPanel champs = new JPanel(new GridLayout(0, 1, 0, 6));
        champs.setBackground(Charte.SURFACE);
        champs.setBorder(BorderFactory.createEmptyBorder(20, 24, 8, 24));
        JLabel stock = new JLabel("Stock utilisable : " + produit.stockUtilisable() + " " + produit.unite()
                + (entree ? "" : "  •  sortie dans les lots qui périment le plus tôt"));
        stock.setFont(Charte.police(Font.BOLD, 14));
        stock.setForeground(Charte.PRIMAIRE);
        champs.add(stock);
        ProduitDialog.ajouter(champs, "Quantité (" + produit.unite() + ") *", quantite);
        if (entree) {
            ProduitDialog.ajouter(champs, "Numéro de lot (inscrit sur l'emballage)", numeroLot);
            String obligatoire = produit.categorie().peremptionObligatoire() ? " *" : "";
            ProduitDialog.ajouter(champs, "Date de péremption" + obligatoire, peremption);
            if (!produit.categorie().peremptionObligatoire()) {
                sansPeremption.setOpaque(false);
                sansPeremption.addActionListener(e -> peremption.setEnabled(!sansPeremption.isSelected()));
                champs.add(sansPeremption);
            }
        }
        ProduitDialog.ajouter(champs, entree ? "Motif (par défaut : Livraison)" : "Motif (par défaut : Utilisation au "
                + "cabinet)", motif);
        champs.add(message);

        JButton annuler = Ui.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        enregistrer.addActionListener(e -> {
            if (quantite.getEditor() instanceof JSpinner.DefaultEditor ed) {
                try {
                    ed.commitEdit();
                } catch (java.text.ParseException ignoree) {
                    // la valeur précédente reste en place
                }
            }
            int q = (Integer) quantite.getValue();
            String lot = numeroLot.getText();
            LocalDate date = sansPeremption.isSelected() ? null : Ui.lireDate(peremption);
            String m = motif.getText();
            Ui.executer(enregistrer, message, () -> entree
                    ? controller.entree(produit.id(), q, lot, date, m)
                    : controller.sortie(produit.id(), q, m), d -> {
                        apres.accept(d);
                        dispose();
                    });
        });
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setBackground(Charte.SURFACE);
        boutons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE));
        boutons.add(annuler);
        boutons.add(enregistrer);
        setLayout(new BorderLayout());
        add(champs, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer);
        setSize(new Dimension(520, entree ? 520 : 360));
        setLocationRelativeTo(parent);
    }
}
