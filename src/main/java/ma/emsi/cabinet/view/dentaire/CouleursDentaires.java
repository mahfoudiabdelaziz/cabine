package ma.emsi.cabinet.view.dentaire;

import java.awt.Color;

import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.view.theme.Charte;

/** Couleurs communes au schéma 2D, à la légende et à la vue 3D. Les couleurs se distinguent aussi par leur clarté. */
final class CouleursDentaires {

    static final Color EMAIL = new Color(0xFBF7EE);          // face saine (2D)
    static final Color EMAIL_3D = new Color(0xEEE4CF);       // émail sous la lumière 3D
    static final Color RACINE = new Color(0xE4D2AC);
    static final Color COURONNE = new Color(0xE2BD5B);
    static final Color IMPLANT = new Color(0x8C96A8);
    static final Color ABSENTE = new Color(0xCBD5E1);
    static final Color A_EXTRAIRE = Charte.ROUGE;
    static final Color CONTOUR = new Color(0x94A3B8);

    private CouleursDentaires() {
    }

    static Color face(EtatFace etat) {
        return switch (etat) {
            case SAINE -> EMAIL;
            case CARIE -> Charte.ROUGE;
            case OBTURATION -> Charte.BLEU;
            case FRACTURE -> Charte.ORANGE;
            case A_SURVEILLER -> Charte.VIOLET;
        };
    }

    /** Couleur d'une face en 3D : l'émail sain prend la teinte de la couronne prothétique si la dent en porte une. */
    static Color face3D(EtatFace etat, EtatDent dent) {
        if (dent == EtatDent.ABSENTE) {
            return ABSENTE;
        }
        if (etat == EtatFace.SAINE) {
            return dent == EtatDent.COURONNE ? COURONNE : EMAIL_3D;
        }
        return face(etat);
    }

    /** Couleur qui signale l'état global de la dent (bordure, pastille) ; null pour une dent présente. */
    static Color dent(EtatDent etat) {
        return switch (etat) {
            case PRESENTE -> null;
            case ABSENTE -> ABSENTE;
            case IMPLANT -> IMPLANT;
            case COURONNE -> COURONNE;
            case A_EXTRAIRE -> A_EXTRAIRE;
        };
    }

    /** Texte lisible sur une couleur donnée (blanc sur foncé, encre sur clair). */
    static Color texteSur(Color fond) {
        double l = (0.299 * fond.getRed() + 0.587 * fond.getGreen() + 0.114 * fond.getBlue()) / 255;
        return l < 0.6 ? Charte.TEXTE_INVERSE : Charte.TEXTE;
    }
}
