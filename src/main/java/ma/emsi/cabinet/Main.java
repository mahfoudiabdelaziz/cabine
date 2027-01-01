package ma.emsi.cabinet;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import ma.emsi.cabinet.config.ApplicationContext;
import ma.emsi.cabinet.config.VerificationBase;
import ma.emsi.cabinet.exception.ConfigurationException;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.langue.TraductionAutomatique;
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
        SwingUtilities.invokeLater(() -> {
            LoginFrame connexion = new LoginFrame(contexte);
            connexion.setVisible(true);
            verifierBase(contexte, connexion);
        });
    }

    /** Base d'une version précédente : on explique comment la recréer, au lieu d'une erreur dans chaque écran. */
    private static void verifierBase(ApplicationContext contexte, LoginFrame connexion) {
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return contexte.getBean(VerificationBase.class).tablesManquantes();
            }

            @Override
            protected void done() {
                try {
                    List<String> manquantes = get();
                    if (!manquantes.isEmpty()) {
                        JOptionPane.showMessageDialog(connexion, "La base de données date d'une version précédente (tables manquantes : "
                                + String.join(", ", manquantes.subList(0, Math.min(4, manquantes.size())))
                                + (manquantes.size() > 4 ? "…" : "") + ").\nDans un terminal, à la racine du projet :\n"
                                + "    docker rm -f dentalsoft-mysql\n    docker compose down -v\n    docker compose up -d\n"
                                + "Puis relancez l'application.",
                                "DentalSoft", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    // MySQL arrêté : l'écran de connexion affichera l'erreur au moment de se connecter
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Thème DentalSoft (Swing pur, voir view.theme.Charte pour les couleurs et la police). */
    private static void appliquerLookAndFeel() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        DentalTheme.installer();
    }
}
