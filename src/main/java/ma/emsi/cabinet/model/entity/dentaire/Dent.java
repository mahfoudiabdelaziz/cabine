package ma.emsi.cabinet.model.entity.dentaire;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dent permanente en numérotation FDI : le premier chiffre est le quadrant
 * (1 haut droite, 2 haut gauche, 3 bas gauche, 4 bas droite, côté du patient),
 * le second la position depuis le milieu de l'arcade (1 incisive centrale … 8 dent de sagesse).
 */
public record Dent(int numero) {

    private static final String[] POSITIONS = {
        "Incisive centrale", "Incisive latérale", "Canine", "Première prémolaire",
        "Deuxième prémolaire", "Première molaire", "Deuxième molaire", "Troisième molaire"
    };

    public Dent {
        if (!valide(numero)) {
            throw new IllegalArgumentException("Numéro de dent invalide : " + numero);
        }
    }

    /** Vrai pour 11 à 18, 21 à 28, 31 à 38 et 41 à 48. */
    public static boolean valide(int numero) {
        int quadrant = numero / 10;
        int position = numero % 10;
        return quadrant >= 1 && quadrant <= 4 && position >= 1 && position <= 8;
    }

    public int quadrant() {
        return numero / 10;
    }

    public int position() {
        return numero % 10;
    }

    /** Vrai pour les dents du haut (quadrants 1 et 2). */
    public boolean maxillaire() {
        return quadrant() <= 2;
    }

    /** Vrai pour les dents du côté droit du patient (quadrants 1 et 4). */
    public boolean coteDroit() {
        return quadrant() == 1 || quadrant() == 4;
    }

    public TypeDent type() {
        return switch (position()) {
            case 1, 2 -> TypeDent.INCISIVE;
            case 3 -> TypeDent.CANINE;
            case 4, 5 -> TypeDent.PREMOLAIRE;
            default -> TypeDent.MOLAIRE;
        };
    }

    /** Exemple : « Première molaire inférieure gauche ». */
    public String nom() {
        return POSITIONS[position() - 1] + (maxillaire() ? " supérieure " : " inférieure ")
                + (coteDroit() ? "droite" : "gauche");
    }

    /** Dents du haut dans l'ordre du schéma, vu par le praticien face au patient : 18 … 11 puis 21 … 28. */
    public static List<Dent> arcadeSuperieure() {
        return arcade(1, 2);
    }

    /** Dents du bas dans l'ordre du schéma : 48 … 41 puis 31 … 38. */
    public static List<Dent> arcadeInferieure() {
        return arcade(4, 3);
    }

    /** Les 32 dents : arcade supérieure puis arcade inférieure. */
    public static List<Dent> toutes() {
        List<Dent> dents = new ArrayList<>(arcadeSuperieure());
        dents.addAll(arcadeInferieure());
        return Collections.unmodifiableList(dents);
    }

    private static List<Dent> arcade(int quadrantGauche, int quadrantDroit) {
        List<Dent> dents = new ArrayList<>(16);
        for (int p = 8; p >= 1; p--) {
            dents.add(new Dent(quadrantGauche * 10 + p));
        }
        for (int p = 1; p <= 8; p++) {
            dents.add(new Dent(quadrantDroit * 10 + p));
        }
        return Collections.unmodifiableList(dents);
    }

    @Override
    public String toString() {
        return String.valueOf(numero);
    }
}
