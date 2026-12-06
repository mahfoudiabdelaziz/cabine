package ma.emsi.cabinet.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.controller.LoginController;

/** Fenêtre de connexion. Elle ne parle qu'au LoginController, fourni par l'ApplicationContext. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ApplicationContext contexte;
    private final transient LoginController controller;
    private final JTextField champLogin = new JTextField(20);
    private final JPasswordField champMotDePasse = new JPasswordField(20);
    private final JLabel message = Ui.message();
    private final JButton boutonConnexion = Ui.bouton("Se connecter");

    public LoginFrame(ApplicationContext contexte) {
        super("DentalSoft - Connexion");
        this.contexte = contexte;
        this.controller = contexte.getBean(LoginController.class);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setContentPane(construire());
        getRootPane().setDefaultButton(boutonConnexion);     // touche Entrée = Se connecter
        boutonConnexion.addActionListener(e -> seConnecter());
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
    }

    private JPanel construire() {
        JPanel fond = new JPanel(new GridBagLayout());
        fond.setBackground(Ui.MENU);

        JPanel carte = new JPanel(new GridBagLayout());
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 0, 4, 0);

        carte.add(Ui.titre("DentalSoft"), g);
        carte.add(new JLabel("Connectez-vous pour continuer"), g);
        carte.add(new JLabel("Login"), g);
        carte.add(champLogin, g);
        carte.add(new JLabel("Mot de passe"), g);
        carte.add(champMotDePasse, g);
        carte.add(message, g);
        g.insets = new Insets(12, 0, 0, 0);
        carte.add(boutonConnexion, g);

        fond.add(carte);
        return fond;
    }

    private void seConnecter() {
        String login = champLogin.getText();
        char[] motDePasse = champMotDePasse.getPassword();
        Ui.executer(boutonConnexion, message, () -> controller.connecter(login, motDePasse), utilisateur -> {
            java.util.Arrays.fill(motDePasse, '\0');           // efface le mot de passe de la mémoire
            new MainFrame(contexte).setVisible(true);
            dispose();
        });
        champMotDePasse.setText("");
    }
}
