package ma.emsi.cabinet.view.langue;

import javafx.beans.property.StringProperty;
import javafx.collections.ListChangeListener;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;

/**
 * Même principe que {@link TraductionAutomatique} pour les écrans JavaFX (agenda) : on donne la racine de l'écran,
 * et chaque texte affiché, présent ou ajouté plus tard, passe par le {@link Traducteur}.
 * Les champs de saisie gardent le texte de l'utilisateur ; seule leur indication grise est traduite.
 */
public final class TraductionFx {

    private static final String SUIVI = "langue.suivi";

    private TraductionFx() {
    }

    /** À appeler sur le thread JavaFX, une fois l'écran construit. Sans effet en français. */
    public static void suivre(Parent racine) {
        if (Traducteur.langue() == Langue.FRANCAIS) {
            return;
        }
        if (Traducteur.langue().droiteAGauche()) {
            racine.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        }
        traiter(racine);
    }

    private static void traiter(Node noeud) {
        if (noeud.getProperties().put(SUIVI, Boolean.TRUE) != null) {
            return;                                                     // déjà suivi
        }
        if (noeud instanceof Labeled l) {
            traduire(l.textProperty());
        } else if (noeud instanceof TextInputControl c) {
            traduire(c.promptTextProperty());
            if (c.getText() != null && c.getText().matches("[\\d/: ]+")) {
                c.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);          // « 06/01/2027 09:00 » se lit toujours de gauche à droite
            }
        } else if (noeud instanceof ComboBoxBase<?> c) {
            traduire(c.promptTextProperty());
        }
        if (noeud instanceof Control c) {
            Tooltip infobulle = c.getTooltip();
            if (infobulle != null) {
                traduire(infobulle.textProperty());
            }
        }
        if (noeud instanceof Parent p) {
            p.getChildrenUnmodifiable().forEach(TraductionFx::traiter);
            p.getChildrenUnmodifiable().addListener((ListChangeListener<Node>) c -> {
                while (c.next()) {
                    c.getAddedSubList().forEach(TraductionFx::traiter);
                }
            });
        }
    }

    /** Traduit le texte maintenant et à chaque changement (compteurs, messages d'erreur). */
    private static void traduire(StringProperty texte) {
        remplacer(texte);
        texte.addListener((valeur, avant, apres) -> remplacer(texte));
    }

    private static void remplacer(StringProperty texte) {
        String traduit = Traducteur.t(texte.get());
        if (!texte.isBound() && traduit != null && !traduit.equals(texte.get())) {
            texte.set(traduit);                     // déclenche l'écouteur une fois de plus : le texte ne change alors plus
        }
    }
}
