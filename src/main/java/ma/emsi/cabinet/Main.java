package ma.emsi.cabinet;

import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.langue.TraductionAutomatique;
import java.nio.file.Path;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.exception.ConfigurationException;
import ma.emsi.cabinet.view.theme.DentalTheme;
import ma.emsi.cabinet.view.utilisateur.LoginFrame;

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
        Traducteur.choisir(Traducteur.preference());        // français, anglais ou arabe (choix mémorisé)
        TraductionAutomatique.installer();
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

    /** Thème DentalSoft (Swing pur, voir view.theme.Charte pour les couleurs et la police). */
    private static void appliquerLookAndFeel() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        DentalTheme.installer();
    }
}
