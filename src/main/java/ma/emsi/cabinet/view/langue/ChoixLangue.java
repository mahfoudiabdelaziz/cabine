package ma.emsi.cabinet.view.langue;

import java.awt.Dimension;

import javax.swing.JComboBox;

/**
 * Liste déroulante Français / English / العربية. Chaque langue est écrite dans sa propre langue,
 * pour qu'on la reconnaisse quelle que soit la langue affichée. Choisir une langue rouvre la fenêtre.
 */
public class ChoixLangue extends JComboBox<Langue> {

    private static final long serialVersionUID = 1L;

    /** @param apresChoix action lancée après le changement de langue (rouvrir la fenêtre traduite) */
    public ChoixLangue(Runnable apresChoix) {
        super(Langue.values());
        setSelectedItem(Traducteur.langue());
        setToolTipText("Langue de l'interface");
        setPreferredSize(new Dimension(130, getPreferredSize().height));
        addActionListener(e -> {
            Langue choisie = (Langue) getSelectedItem();
            if (choisie != null && choisie != Traducteur.langue()) {
                Traducteur.choisir(choisie);
                apresChoix.run();
            }
        });
    }
}
