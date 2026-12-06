package ma.emsi.cabinet.view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingWorker;

import ma.emsi.cabinet.exception.CabinetException;
import ma.emsi.cabinet.exception.RepositoryException;

/**
 * Outils communs aux écrans Swing : couleurs de la charte, sélecteur de date,
 * et exécution des appels aux services hors du thread de l'interface (SwingWorker).
 */
public final class Ui {

    public static final Color PRIMAIRE = new Color(0x08, 0x7F, 0x83);
    public static final Color MENU = new Color(0x12, 0x3B, 0x46);
    public static final Color MENU_BOUTON = new Color(0x20, 0x54, 0x60);
    public static final Color FOND = new Color(0xF3, 0xF7, 0xFA);
    public static final Color ERREUR = new Color(0xDC, 0x26, 0x26);
    public static final Color SUCCES = new Color(0x15, 0x80, 0x3D);

    private Ui() {
    }

    public static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 24f));
        l.setForeground(MENU);
        return l;
    }

    public static JLabel message() {
        JLabel l = new JLabel(" ");
        l.setForeground(ERREUR);
        return l;
    }

    public static JButton bouton(String texte) {
        JButton b = new JButton(texte);
        b.setBackground(PRIMAIRE);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    public static void marge(JComponent c, int px) {
        c.setBorder(BorderFactory.createEmptyBorder(px, px, px, px));
    }

    /** Sélecteur de date (Swing n'a pas de DatePicker) : JSpinner au format jj/mm/aaaa. */
    public static JSpinner selecteurDate(LocalDate initiale) {
        JSpinner s = new JSpinner(new SpinnerDateModel());
        s.setEditor(new JSpinner.DateEditor(s, "dd/MM/yyyy"));
        s.setValue(Date.from(initiale.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        return s;
    }

    public static LocalDate lireDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * Exécute un appel (service, base de données) dans un thread de fond pour ne pas figer la fenêtre,
     * puis affiche le résultat sur le thread Swing. Les erreurs sont affichées dans « message ».
     *
     * @param declencheur composant désactivé pendant le travail (bouton), peut être null
     */
    public static <T> void executer(Component declencheur, JLabel message, Callable<T> travail, Consumer<T> succes) {
        if (declencheur != null) {
            declencheur.setEnabled(false);
        }
        message.setForeground(Color.GRAY);
        message.setText("Chargement…");
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                if (declencheur != null) {
                    declencheur.setEnabled(true);
                }
                try {
                    T resultat = get();
                    message.setText(" ");
                    succes.accept(resultat);
                } catch (ExecutionException e) {
                    afficherErreur(message, e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    public static void afficherErreur(JLabel message, Throwable erreur) {
        message.setForeground(ERREUR);
        if (erreur instanceof CabinetException) {
            message.setText(erreur.getMessage());              // erreur métier : message prévu pour l'utilisateur
        } else if (erreur instanceof RepositoryException) {
            erreur.printStackTrace();                            // détail technique dans la console
            message.setText("Erreur de base de données. Vérifiez que MySQL est démarré (docker compose up -d).");
        } else {
            erreur.printStackTrace();
            message.setText("Erreur inattendue : " + erreur);
        }
    }

    public static void afficherSucces(JLabel message, String texte) {
        message.setForeground(SUCCES);
        message.setText(texte);
    }
}
