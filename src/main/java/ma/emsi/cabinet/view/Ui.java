package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.JDialog;

import ma.emsi.cabinet.exception.CabinetException;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;

/**
 * Outils communs aux écrans Swing : couleurs de la charte, sélecteur de date,
 * et exécution des appels aux services hors du thread de l'interface (SwingWorker).
 */
public final class Ui {

    // Couleurs de la charte (view.theme.Charte), gardées ici pour les écrans qui les utilisent déjà.
    public static final Color PRIMAIRE = Charte.PRIMAIRE;
    public static final Color MENU = Charte.TEXTE;
    public static final Color MENU_BOUTON = Charte.TEXTE_MOYEN;
    public static final Color FOND = Charte.FOND;
    public static final Color ERREUR = Charte.ROUGE;
    public static final Color SUCCES = Charte.VERT;

    /** Heure du dernier message de réussite, pour ne pas l'effacer pendant le rechargement qui le suit. */
    private static final String REUSSITE = "ui.reussite";
    private static final long DUREE_REUSSITE = 1_500_000_000L;               // 1,5 s, en nanosecondes

    private Ui() {
    }

    public static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 24));
        l.setForeground(Charte.TEXTE);
        return l;
    }

    public static JLabel message() {
        JLabel l = new JLabel(" ");
        l.setForeground(ERREUR);
        return l;
    }

    /** Bouton d'action principal (fond plein, couleur primaire). */
    public static JButton bouton(String texte) {
        JButton b = new JButton(texte);
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.PRIMAIRE);
        b.setFocusPainted(false);
        return b;
    }

    /** Bouton d'action secondaire (fond blanc, contour fin). */
    public static JButton boutonSecondaire(String texte) {
        JButton b = new JButton(texte);
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
        return b;
    }

    public static void marge(JComponent c, int px) {
        c.setBorder(BorderFactory.createEmptyBorder(px, px, px, px));
    }

    /** Contenu qui suit la largeur visible et ne défile (en hauteur) que si l'écran est trop petit. */
    public static JScrollPane defilant(JComponent contenu) {
        PanneauDefilant panneau = new PanneauDefilant();
        panneau.setLayout(new BorderLayout());
        panneau.setOpaque(false);
        panneau.add(contenu, BorderLayout.CENTER);
        JScrollPane defilement = new JScrollPane(panneau);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(18);
        return defilement;
    }

    /**
     * Donne sa taille à une boîte de dialogue et la centre sur sa fenêtre : la place du contenu, au moins
     * {@code largeur} × {@code hauteur}, sans dépasser l'écran. La barre de titre (différente sur chaque système)
     * s'ajoute à cette taille : elle ne cache donc jamais les boutons du bas.
     */
    public static void ajuster(JDialog dialogue, int largeur, int hauteur) {
        dialogue.pack();
        Insets cadre = dialogue.getInsets();
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialogue.setSize(
                Math.min(ecran.width, Math.max(dialogue.getWidth(), largeur + cadre.left + cadre.right)),
                Math.min(ecran.height, Math.max(dialogue.getHeight(), hauteur + cadre.top + cadre.bottom)));
        dialogue.setLocationRelativeTo(dialogue.getOwner());
    }

    /** Largeurs souhaitées des colonnes, dans l'ordre du tableau. */
    public static void largeurs(JTable table, int... pixels) {
        for (int i = 0; i < pixels.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(pixels[i]);
        }
    }

    /** Montants et quantités alignés à droite (le titre de la colonne suit). */
    public static void aDroite(JTable table, int... colonnes) {
        DefaultTableCellRenderer droite = new DefaultTableCellRenderer();
        droite.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int colonne : colonnes) {
            table.getColumnModel().getColumn(colonne).setCellRenderer(droite);
        }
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
     * Une réussite affichée juste avant (« Compte enregistré ») reste lisible pendant le rechargement de la liste.
     *
     * @param declencheur composant désactivé pendant le travail (bouton), peut être null
     */
    public static <T> void executer(Component declencheur, JLabel message, Callable<T> travail, Consumer<T> succes) {
        if (declencheur != null) {
            declencheur.setEnabled(false);
        }
        if (!reussiteRecente(message)) {
            message.setForeground(Charte.TEXTE_DOUX);
            message.setText("Chargement…");
        }
        String attente = message.getText();                                  // texte affiché, traduit au besoin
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
                    if (!reussiteRecente(message) && message.getText().equals(attente)) {
                        message.setText(" ");
                    }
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
        message.putClientProperty(REUSSITE, System.nanoTime());
    }

    /** Vrai si un message de réussite vient d'être affiché : un rechargement ne doit pas l'effacer. */
    public static boolean reussiteRecente(JLabel message) {
        return message.getClientProperty(REUSSITE) instanceof Long heure
                && System.nanoTime() - heure < DUREE_REUSSITE && !message.getText().isBlank();
    }
}
