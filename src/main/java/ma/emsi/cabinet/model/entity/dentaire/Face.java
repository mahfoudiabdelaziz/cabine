package ma.emsi.cabinet.model.entity.dentaire;

/**
 * Les cinq faces de la couronne d'une dent.
 * <ul>
 *   <li>Vestibulaire : côté joue ou lèvre (extérieur).</li>
 *   <li>Linguale : côté langue (intérieur) ; on dit « palatine » pour les dents du haut.</li>
 *   <li>Mésiale : côté tourné vers le milieu de l'arcade.</li>
 *   <li>Distale : côté tourné vers le fond de la bouche.</li>
 *   <li>Occlusale : face qui mastique ; on dit « bord incisif » pour les incisives et les canines.</li>
 * </ul>
 */
public enum Face {
    VESTIBULAIRE,
    LINGUALE,
    MESIALE,
    DISTALE,
    OCCLUSALE;

    /** Nom de la face pour cette dent (palatine en haut, bord incisif à l'avant). */
    public String libelle(Dent dent) {
        return switch (this) {
            case VESTIBULAIRE -> "Vestibulaire";
            case LINGUALE -> dent.maxillaire() ? "Palatine" : "Linguale";
            case MESIALE -> "Mésiale";
            case DISTALE -> "Distale";
            case OCCLUSALE -> dent.type().anterieure() ? "Bord incisif" : "Occlusale";
        };
    }

    /** Abréviation utilisée par les dentistes : V, L ou P, M, D, O ou I. */
    public String code(Dent dent) {
        return switch (this) {
            case VESTIBULAIRE -> "V";
            case LINGUALE -> dent.maxillaire() ? "P" : "L";
            case MESIALE -> "M";
            case DISTALE -> "D";
            case OCCLUSALE -> dent.type().anterieure() ? "I" : "O";
        };
    }
}
