package ma.emsi.cabinet.view.stock;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.service.impl.stock.StockServiceImpl;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.theme.Charte;

/** Création ou modification d'un produit du stock. */
public class ProduitDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JTextField nom = new JTextField();
    private final JComboBox<CategorieProduit> categorie = new JComboBox<>(CategorieProduit.values());
    private final JTextField unite = new JTextField();
    private final JSpinner seuil = new JSpinner(new SpinnerNumberModel(5, 0, StockServiceImpl.QUANTITE_MAX, 1));
    private final JTextField fournisseur = new JTextField();
    private final JButton enregistrer = Ui.bouton("Enregistrer");
    private final JLabel message = Ui.message();

    /** @param existant produit à modifier, ou null pour un nouveau produit */
    public ProduitDialog(Window parent, StockController controller, ProduitStockDto existant,
                         Consumer<ProduitStockDto> apres) {
        super(parent, existant == null ? "Nouveau produit" : "Modifier le produit", ModalityType.APPLICATION_MODAL);
        if (existant != null) {
            nom.setText(existant.nom());
            categorie.setSelectedItem(existant.categorie());
            unite.setText(existant.unite());
            seuil.setValue(existant.seuilAlerte());
            fournisseur.setText(existant.fournisseur() == null ? "" : existant.fournisseur());
        }
        JPanel champs = new JPanel(new GridLayout(0, 1, 0, 6));
        champs.setBackground(Charte.SURFACE);
        champs.setBorder(BorderFactory.createEmptyBorder(20, 24, 8, 24));
        ajouter(champs, "Nom du produit *", nom);
        ajouter(champs, "Catégorie * (date de péremption obligatoire pour un médicament)", categorie);
        ajouter(champs, "Unité * (carpule, boîte, flacon, paquet…)", unite);
        ajouter(champs, "Seuil d'alerte : « à commander » à partir de ce stock", seuil);
        ajouter(champs, "Fournisseur", fournisseur);
        champs.add(message);

        JButton annuler = Ui.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        enregistrer.addActionListener(e -> {
            String n = nom.getText();
            CategorieProduit c = (CategorieProduit) categorie.getSelectedItem();
            String u = unite.getText();
            int s = (Integer) seuil.getValue();
            String f = fournisseur.getText();
            Ui.executer(enregistrer, message, () -> existant == null
                    ? controller.creerProduit(n, c, u, s, f)
                    : controller.modifierProduit(existant.id(), n, c, u, s, f), p -> {
                        apres.accept(p);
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
        setSize(new Dimension(520, 520));
        setLocationRelativeTo(parent);
    }

    static void ajouter(JPanel p, String libelle, JComponent champ) {
        JLabel l = new JLabel(libelle);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        p.add(l);
        p.add(champ);
    }
}
