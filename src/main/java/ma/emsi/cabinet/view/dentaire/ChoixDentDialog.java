package ma.emsi.cabinet.view.dentaire;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;

import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.theme.Charte;

/**
 * Choix de la dent d'un acte pendant la consultation : le médecin clique sur la dent dans le schéma du patient
 * au lieu de taper son numéro FDI.
 */
public class ChoixDentDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public ChoixDentDialog(Window parent, SchemaDentaireController controller, long idDossier, IntConsumer choix) {
        super(parent, "Choisir la dent de l'acte", ModalityType.APPLICATION_MODAL);
        SchemaDentaireVue vue = new SchemaDentaireVue(controller, "Cliquez sur la dent de l'acte");
        vue.setAuChoix((numero, face) -> {
            choix.accept(numero);
            dispose();
        });
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setBackground(Charte.SURFACE);
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        contenu.add(vue, BorderLayout.CENTER);
        JButton annuler = Ui.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        bas.setBackground(Charte.SURFACE);
        bas.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE));
        bas.add(annuler);
        setLayout(new BorderLayout());
        add(contenu, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        setSize(new Dimension(1120, 560));
        setLocationRelativeTo(parent);
        vue.afficherDossier(idDossier);
    }
}
