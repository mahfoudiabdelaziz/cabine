package ma.emsi.cabinet.view.consultation;

import java.awt.Color;
import java.awt.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingWorker;
import javax.swing.border.Border;

import ma.emsi.cabinet.exception.CabinetException;
import ma.emsi.cabinet.exception.RepositoryException;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.view.Ui;

/**
 * Affichage des erreurs d'un écran du module : message général + champs en erreur entourés de rouge
 * (« afficher les erreurs par champ »). Exécute aussi les appels hors du thread Swing, comme Ui.executer,
 * mais en comprenant les exceptions de la couche service (ServiceException, ChampsInvalidesException).
 */
final class Erreurs {

    private static final Border BORD_ERREUR = BorderFactory.createLineBorder(Ui.ERREUR, 2);

    private final JLabel message;
    private final Map<String, JComponent> champs = new HashMap<>();
    private final Map<JComponent, Border> bordsOrigine = new HashMap<>();
    private final Map<JComponent, String> infobullesOrigine = new HashMap<>();

    Erreurs(JLabel message) {
        this.message = message;
    }

    /** Associe une clé d'erreur du service (« date », « dent »...) au composant qui la saisit. */
    Erreurs champ(String cle, JComponent composant) {
        champs.put(cle, composant);
        return this;
    }

    /** Lance un appel en arrière-plan ; le déclencheur est désactivé pendant le travail. */
    <T> void executer(Component declencheur, Callable<T> travail, Consumer<T> succes) {
        boolean garder = Ui.reussiteRecente(message);           // « Acte enregistré », puis rechargement de la liste
        if (!garder) {
            effacer();
            message.setForeground(Color.GRAY);
            message.setText("Chargement…");
        }
        if (declencheur != null) {
            declencheur.setEnabled(false);
        }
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
                    if (!garder) {
                        message.setText(" ");
                    }
                    succes.accept(resultat);
                } catch (ExecutionException e) {
                    afficher(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Rechargement discret (ex. historique après un enregistrement) : le message affiché à l'utilisateur
     * (« Consultation enregistrée ») n'est pas effacé ; seul un échec l'écrase.
     */
    <T> void executerEnFond(Callable<T> travail, Consumer<T> succes) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (ExecutionException e) {
                    afficher(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    void afficher(Throwable erreur) {
        effacer();
        message.setForeground(Ui.ERREUR);
        if (erreur instanceof ChampsInvalidesException ci) {
            ci.getErreurs().forEach((cle, texte) -> marquer(cle, texte));
            message.setText("<html>" + String.join("<br>", ci.getErreurs().values()) + "</html>");
        } else if (erreur instanceof ServiceException && erreur.getCause() instanceof RepositoryException) {
            erreur.printStackTrace();                       // échec technique dans une transaction
            message.setText("Erreur de base de données. Vérifiez que MySQL est démarré (docker compose up -d).");
        } else if (erreur instanceof ServiceException || erreur instanceof CabinetException) {
            message.setText(erreur.getMessage());           // règle métier : message prévu pour l'utilisateur
        } else {
            Ui.afficherErreur(message, erreur);              // RepositoryException et erreurs inattendues
        }
    }

    void succes(String texte) {
        effacer();
        Ui.afficherSucces(message, texte);
    }

    /** Erreur détectée par l'écran lui-même (ex. prix qui n'est pas un nombre). */
    void erreurSaisie(String cle, String texte) {
        effacer();
        marquer(cle, texte);
        message.setForeground(Ui.ERREUR);
        message.setText(texte);
    }

    void effacer() {
        bordsOrigine.forEach(JComponent::setBorder);
        infobullesOrigine.forEach(JComponent::setToolTipText);
        bordsOrigine.clear();
        infobullesOrigine.clear();
        message.setText(" ");
    }

    private void marquer(String cle, String texte) {
        JComponent c = champs.get(cle);
        if (c == null) {
            return;
        }
        bordsOrigine.putIfAbsent(c, c.getBorder());
        infobullesOrigine.putIfAbsent(c, c.getToolTipText());
        c.setBorder(BORD_ERREUR);
        c.setToolTipText(texte);
    }
}
