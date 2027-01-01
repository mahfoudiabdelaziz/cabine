package ma.emsi.cabinet.view.dentaire;

import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.Face;

/**
 * Correspondance entre la géométrie dessinée et les faces d'une dent, pour le schéma 2D et pour la vue 3D.
 * Aucune dépendance graphique : la logique est testée sans écran.
 *
 * <p>Schéma 2D : chaque dent est un carré découpé en cinq zones (quatre trapèzes autour d'un carré central),
 * vu par le praticien face au patient. En haut du schéma, le côté vestibulaire est vers le haut ; en bas,
 * il est vers le bas. Les dents du côté droit du patient sont à gauche du schéma, donc leur face mésiale
 * (vers le milieu) est à droite du carré.</p>
 *
 * <p>Vue 3D : repère JavaFX (x vers la droite, y vers le bas, z vers le fond). La dent est modélisée couronne
 * vers le haut, face vestibulaire tournée vers la caméra (z négatif) ; les dents du haut sont ensuite
 * retournées d'un demi-tour autour de z, ce qui inverse le sens des x.</p>
 */
public final class GeometrieDent {

    /** Zones du carré d'une dent dans le schéma 2D. */
    public enum Zone { HAUT, BAS, GAUCHE, DROITE, CENTRE }

    /** Le carré central (face occlusale) occupe de 30 % à 70 % du côté. */
    public static final double CENTRE_DEBUT = 0.3;
    public static final double CENTRE_FIN = 0.7;

    private GeometrieDent() {
    }

    /**
     * Zone du point (x, y) dans le carré de côté t (origine en haut à gauche), ou null s'il est en dehors.
     * Les quatre zones extérieures sont séparées par les diagonales du carré.
     */
    public static Zone zoneA(double x, double y, double t) {
        if (x < 0 || y < 0 || x > t || y > t) {
            return null;
        }
        if (x >= t * CENTRE_DEBUT && x <= t * CENTRE_FIN && y >= t * CENTRE_DEBUT && y <= t * CENTRE_FIN) {
            return Zone.CENTRE;
        }
        double dx = x - t / 2;
        double dy = y - t / 2;
        if (Math.abs(dy) >= Math.abs(dx)) {
            return dy < 0 ? Zone.HAUT : Zone.BAS;
        }
        return dx < 0 ? Zone.GAUCHE : Zone.DROITE;
    }

    /** Face représentée par une zone du carré, selon l'arcade et le côté de la dent. */
    public static Face faceDeZone(Zone zone, Dent dent) {
        return switch (zone) {
            case CENTRE -> Face.OCCLUSALE;
            case HAUT -> dent.maxillaire() ? Face.VESTIBULAIRE : Face.LINGUALE;
            case BAS -> dent.maxillaire() ? Face.LINGUALE : Face.VESTIBULAIRE;
            case DROITE -> dent.coteDroit() ? Face.MESIALE : Face.DISTALE;
            case GAUCHE -> dent.coteDroit() ? Face.DISTALE : Face.MESIALE;
        };
    }

    /** Zone du carré où se trouve une face (inverse de {@link #faceDeZone}). */
    public static Zone zoneDeFace(Face face, Dent dent) {
        for (Zone z : Zone.values()) {
            if (faceDeZone(z, dent) == face) {
                return z;
            }
        }
        throw new IllegalArgumentException("Face sans zone : " + face);
    }

    /**
     * Vue 3D : vrai si la face mésiale est du côté des x positifs dans le repère du modèle (avant le retournement
     * des dents du haut). À l'écran, la face mésiale doit regarder le milieu de la bouche : vers la droite pour
     * les dents de droite du patient (quadrants 1 et 4), vers la gauche pour les autres. Le demi-tour des dents
     * du haut inverse les x, d'où les quadrants 2 et 4.
     */
    public static boolean mesialVersXPositif(Dent dent) {
        return dent.quadrant() == 2 || dent.quadrant() == 4;
    }

    /**
     * Vue 3D : face d'un point de la paroi de la couronne, d'après sa direction horizontale (cos, sin) autour de l'axe
     * de la dent (x : mésio-distal, z : vestibulo-lingual). Les quatre secteurs sont séparés à 45°.
     */
    public static Face faceLaterale(double cos, double sin, boolean mesialVersXPositif) {
        if (Math.abs(sin) >= Math.abs(cos)) {
            return sin < 0 ? Face.VESTIBULAIRE : Face.LINGUALE;
        }
        boolean versXPositif = cos > 0;
        return versXPositif == mesialVersXPositif ? Face.MESIALE : Face.DISTALE;
    }

    /** Signe de x (à l'écran, dent orientée) où se trouve la face mésiale : +1 à droite, -1 à gauche. */
    public static int coteEcranMesial(Dent dent) {
        return dent.coteDroit() ? 1 : -1;
    }
}
