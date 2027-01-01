package ma.emsi.cabinet.view.palette.layout;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.*;
import ma.emsi.cabinet.view.palette.Theme;

/** Panneau droit optionnel regroupant les actions du contexte courant ; réduit aux icônes sur un petit écran. */
public final class ContextSidebar extends JPanel {

    private static final int LARGEUR = 235;
    private static final int LARGEUR_REDUITE = 74;
    private static final int SEUIL = 1100;                       // largeur de l'écran Patients

    private final JPanel actions = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
    private final JLabel title = new JLabel("Actions rapides",
            Theme.symbol(Theme.Symbol.SETTINGS, 19, Theme.PRIMARY), JLabel.LEADING);
    private final ComponentAdapter taille = new ComponentAdapter() {
        @Override public void componentResized(ComponentEvent event) { adapter(); }
    };
    private boolean reduit;

    public ContextSidebar() {
        super(new BorderLayout(0, Theme.SPACE_MD));
        setBackground(Theme.SURFACE);
        title.setFont(Theme.font(java.awt.Font.BOLD, 17));
        add(title, BorderLayout.NORTH);
        actions.setOpaque(false);
        var holder = new JPanel(new BorderLayout()); holder.setOpaque(false);
        holder.add(actions, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);
        appliquer();
    }

    public void setActions(JButton... buttons) {
        actions.removeAll();
        for (var button : buttons) {
            button.putClientProperty("libelle", button.getText());
            actions.add(button);
        }
        appliquer();
    }

    @Override public void addNotify() {
        super.addNotify();
        getParent().addComponentListener(taille);
    }

    @Override public void removeNotify() {
        if (getParent() != null) getParent().removeComponentListener(taille);
        super.removeNotify();
    }

    private void adapter() {
        boolean petit = getParent() != null && getParent().getWidth() > 0 && getParent().getWidth() < SEUIL;
        if (petit != reduit) {
            reduit = petit;
            appliquer();
        }
    }

    private void appliquer() {
        setPreferredSize(new Dimension(reduit ? LARGEUR_REDUITE : LARGEUR, 0));
        int marge = reduit ? 12 : Theme.SPACE_MD;
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(Theme.SPACE_MD, marge, Theme.SPACE_MD, marge)));
        title.setVisible(!reduit);
        for (var component : actions.getComponents()) {
            if (component instanceof JButton button) {
                var libelle = (String) button.getClientProperty("libelle");
                button.setText(reduit ? null : libelle);
                button.setToolTipText(reduit ? libelle : null);
                button.setHorizontalAlignment(reduit ? JButton.CENTER : JButton.LEADING);
            }
        }
        revalidate(); repaint();
    }
}
