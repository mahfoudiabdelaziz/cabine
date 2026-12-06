package ma.emsi.cabinet;

import java.nio.file.Path;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.exception.ConfigurationException;
import ma.emsi.cabinet.view.LoginFrame;

/**
 * Point d'entrée. Lit application.properties (à côté du JAR, ou chemin donné en argument),
 * assemble l'application avec l'ApplicationContext, puis ouvre la fenêtre de connexion.
 *
 * <pre>java -jar dentalsoft.jar                      (application.properties dans le dossier courant)
 * java -jar dentalsoft.jar C:\config\app.properties</pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Path configuration = Path.of(args.length > 0 ? args[0] : "application.properties");
        appliquerLookAndFeel();
        ApplicationContext contexte;
        try {
            contexte = ApplicationContext.depuisFichier(configuration);
        } catch (ConfigurationException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, e.getMessage(), "DentalSoft - erreur de configuration",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        SwingUtilities.invokeLater(() -> new LoginFrame(contexte).setVisible(true));
    }

    private static void appliquerLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // apparence par défaut de Swing
        }
    }
}
