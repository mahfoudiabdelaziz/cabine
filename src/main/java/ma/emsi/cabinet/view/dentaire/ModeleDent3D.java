package ma.emsi.cabinet.view.dentaire;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.TypeDent;

/**
 * Modèle 3D procédural d'une dent, construit à partir de son type (incisive, canine, prémolaire, molaire).
 *
 * <p>La couronne est une surface paramétrée : autour de l'axe, la section est une « super-ellipse »
 * (ovale plus ou moins carré) dont la taille varie avec la hauteur ; le dessus porte les cuspides.
 * Chaque petit carré de la surface est rangé dans la face (V, L, M, D, O) vers laquelle il est tourné :
 * on obtient cinq maillages, coloriés et cliquables séparément. Les racines sont des tubes effilés.</p>
 *
 * <p>Repère JavaFX : y vers le bas. La dent est construite couronne vers le haut (y négatif), collet en y = 0,
 * racines vers le bas, face vestibulaire tournée vers la caméra (z négatif). Unité : 1 mm = {@value #ECHELLE}.</p>
 */
final class ModeleDent3D {

    static final double ECHELLE = 10;
    private static final int NU = 72;      // points autour de l'axe
    private static final int NV = 14;      // rangées de la paroi, du collet au bord
    private static final int NW = 10;      // anneaux du dessus, du bord au centre

    /**
     * Dent construite.
     * @param noeud   couronne et racines, centrées verticalement autour de y = 0
     * @param hauteur hauteur totale (couronne et racines) en unités de scène, pour placer la caméra
     */
    record Modele(Group noeud, Map<Face, MeshView> faces, double hauteur) {
    }

    /** Dimensions en mm : demi-largeurs a (mésio-distale) et b (vestibulo-linguale), hauteurs et forme de la section. */
    private record Gabarit(double a, double b, double hauteur, double relief, double exposant, double racine) {
    }

    private ModeleDent3D() {
    }

    static Modele construire(Dent dent, EtatDent etat) {
        Gabarit g = gabarit(dent);
        TypeDent type = dent.type();
        boolean mesialPositif = GeometrieDent.mesialVersXPositif(dent);

        double[][][] points = surfaceCouronne(type, g);
        int rangees = points.length;
        Map<Face, Maillage> maillages = new EnumMap<>(Face.class);
        for (Face f : Face.values()) {
            maillages.put(f, new Maillage());
        }
        for (int r = 0; r < rangees - 1; r++) {
            boolean dessus = r >= NV;
            for (int i = 0; i < NU; i++) {
                int j = (i + 1) % NU;
                double u = 2 * Math.PI * (i + 0.5) / NU;
                Face f = dessus ? Face.OCCLUSALE : GeometrieDent.faceLaterale(Math.cos(u), Math.sin(u), mesialPositif);
                Maillage m = maillages.get(f);
                double[] p00 = points[r][i];
                double[] p01 = points[r][j];
                double[] p10 = points[r + 1][i];
                double[] p11 = points[r + 1][j];
                if (r == rangees - 2) {                 // dernier anneau : éventail vers le sommet
                    m.triangle(cle(r, i), p00, cle(r, j), p01, cle(r + 1, 0), p10);
                } else {
                    m.triangle(cle(r, i), p00, cle(r, j), p01, cle(r + 1, i), p10);
                    m.triangle(cle(r, j), p01, cle(r + 1, j), p11, cle(r + 1, i), p10);
                }
            }
        }

        Map<Face, MeshView> faces = new EnumMap<>(Face.class);
        Group noeud = new Group();
        for (Face f : Face.values()) {
            MeshView v = new MeshView(maillages.get(f).versMesh());
            v.setMaterial(materiau(CouleursDentaires.EMAIL_3D));
            v.setUserData(f);
            faces.put(f, v);
            noeud.getChildren().add(v);
        }
        Group racines = etat == EtatDent.IMPLANT ? implant(g) : racines(dent, type, g);
        racines.setMouseTransparent(true);
        noeud.getChildren().add(racines);

        double haut = (g.hauteur() + g.relief()) * ECHELLE;
        double bas = g.racine() * ECHELLE;
        noeud.setTranslateY((haut - bas) / 2);       // centre la dent entière sur y = 0
        return new Modele(noeud, faces, haut + bas);
    }

    private static Gabarit gabarit(Dent dent) {
        double echelle = dent.position() == 8 ? 0.9 : dent.position() == 7 ? 0.95 : 1;
        Gabarit g = switch (dent.type()) {
            case MOLAIRE -> new Gabarit(5.2, 5.0, 6.8, 1.7, 3.0, 12.0);
            case PREMOLAIRE -> new Gabarit(3.6, 4.3, 7.6, 2.0, 2.4, 14.0);
            case CANINE -> new Gabarit(3.9, 4.0, 9.6, 2.4, 2.1, 16.5);
            case INCISIVE -> !dent.maxillaire() ? new Gabarit(2.8, 3.0, 9.0, 0.4, 2.4, 12.0)
                    : dent.position() == 1 ? new Gabarit(4.3, 3.4, 10.5, 0.5, 2.4, 12.5)
                    : new Gabarit(3.4, 3.1, 9.0, 0.4, 2.4, 12.0);
        };
        return new Gabarit(g.a() * echelle, g.b() * echelle, g.hauteur() * echelle, g.relief() * echelle,
                g.exposant(), g.racine() * echelle);
    }

    /**
     * Points de la couronne : rangées 0 à NV pour la paroi (du collet au bord), puis NW - 1 anneaux pour le dessus,
     * puis le sommet (une seule colonne utile).
     */
    private static double[][][] surfaceCouronne(TypeDent type, Gabarit g) {
        int rangees = NV + 1 + (NW - 1) + 1;
        double[][][] p = new double[rangees][NU][];
        double[] bord = profil(type, 1);
        double sommet = 0;
        for (int i = 0; i < NU; i++) {
            double u = 2 * Math.PI * i / NU;
            double cx = superEllipse(Math.cos(u), g.exposant());
            double sz = superEllipse(Math.sin(u), g.exposant());
            for (int r = 0; r <= NV; r++) {
                double t = (double) r / NV;
                double[] s = profil(type, t);
                p[r][i] = mm(g.a() * s[0] * cx, -g.hauteur() * t, g.b() * s[1] * sz);
            }
            for (int k = 1; k < NW; k++) {
                double w = (double) k / NW;
                double rayon = 1 - w;
                double y = -(g.hauteur() + g.relief() * relief(type, w, u));
                p[NV + k][i] = mm(g.a() * bord[0] * cx * rayon, y, g.b() * bord[1] * sz * rayon);
            }
            sommet += relief(type, (NW - 1.0) / NW, u);
        }
        double ySommet = -(g.hauteur() + g.relief() * sommetRelief(type, sommet / NU));
        for (int i = 0; i < NU; i++) {
            p[rangees - 1][i] = mm(0, ySommet, 0);
        }
        return p;
    }

    /** Facteurs de largeur (mésio-distale, vestibulo-linguale) de la section à la hauteur t (0 collet, 1 bord). */
    private static double[] profil(TypeDent type, double t) {
        return switch (type) {
            case MOLAIRE, PREMOLAIRE -> {
                double s = 0.82 + 0.18 * Math.sin(Math.PI * (0.15 + 0.75 * t));   // bombé au tiers occlusal
                yield new double[] {s, s};
            }
            case CANINE -> new double[] {0.80 + 0.2 * Math.sin(Math.PI * (0.1 + 0.8 * t)), 0.98 - 0.30 * Math.pow(t, 1.6)};
            case INCISIVE -> new double[] {0.74 + 0.30 * Math.pow(t, 0.7), 1.0 - 0.64 * Math.pow(t, 1.4)};
        };
    }

    /** Hauteur relative (0 à 1) du dessus, à la distance w du bord (0 bord, 1 centre) et à l'angle u. */
    private static double relief(TypeDent type, double w, double u) {
        return switch (type) {
            case MOLAIRE -> Math.sin(Math.PI * w * 0.92) * (0.35 + 0.65 * (0.5 - 0.5 * Math.cos(4 * u)));
            case PREMOLAIRE -> Math.sin(Math.PI * w * 0.92) * (0.35 + 0.65 * (0.5 - 0.5 * Math.cos(2 * u)));
            case CANINE -> Math.pow(w, 1.25);
            case INCISIVE -> 0.25 * Math.sin(Math.PI * w);
        };
    }

    private static double sommetRelief(TypeDent type, double moyenneDernierAnneau) {
        return switch (type) {
            case MOLAIRE, PREMOLAIRE -> moyenneDernierAnneau * 0.8;   // fosse centrale
            case CANINE -> 1.0;                                       // pointe
            case INCISIVE -> 0;
        };
    }

    private static double superEllipse(double c, double exposant) {
        return Math.signum(c) * Math.pow(Math.abs(c), 2 / exposant);
    }

    // ----- Racines

    private static Group racines(Dent dent, TypeDent type, Gabarit g) {
        Group groupe = new Group();
        double[] collet = profil(type, 0);
        double a = g.a() * collet[0];
        double b = g.b() * collet[1];
        int n = type.racines(dent.maxillaire());
        PhongMaterial m = materiau(CouleursDentaires.RACINE);
        if (n == 1) {
            groupe.getChildren().add(tube(0, 0, 0, 0, a * 0.82, b * 0.82, g.racine(), m));
        } else if (n == 2) {                                 // molaire du bas : racines mésiale et distale
            groupe.getChildren().add(tube(-a * 0.42, 0, -a * 0.18, 0, a * 0.40, b * 0.72, g.racine(), m));
            groupe.getChildren().add(tube(a * 0.42, 0, a * 0.18, 0, a * 0.40, b * 0.72, g.racine(), m));
        } else {                                             // molaire du haut : deux vestibulaires, une palatine
            groupe.getChildren().add(tube(-a * 0.40, -b * 0.35, -a * 0.18, -b * 0.10, a * 0.32, b * 0.38,
                    g.racine() * 0.92, m));
            groupe.getChildren().add(tube(a * 0.40, -b * 0.35, a * 0.18, -b * 0.10, a * 0.32, b * 0.38,
                    g.racine() * 0.92, m));
            groupe.getChildren().add(tube(0, b * 0.40, 0, b * 0.22, a * 0.42, b * 0.42, g.racine(), m));
        }
        return groupe;
    }

    /** Tube effilé du collet (y légèrement au-dessus de 0, caché dans la couronne) jusqu'à l'apex (y = longueur). */
    private static MeshView tube(double ox, double oz, double ecartX, double ecartZ, double ra, double rb,
                                 double longueur, PhongMaterial m) {
        int rangs = 12;
        Maillage maillage = new Maillage();
        double[][][] p = new double[rangs + 1][NU][];
        for (int r = 0; r <= rangs; r++) {
            double t = (double) r / rangs;
            double y = -0.6 + (longueur + 0.6) * t;
            double effile = 1 - 0.88 * Math.pow(t, 1.5);
            double cx = ox + ecartX * t * t;
            double cz = oz + ecartZ * t * t;
            for (int i = 0; i < NU; i++) {
                double u = 2 * Math.PI * i / NU;
                p[r][i] = mm(cx + ra * effile * Math.cos(u), y, cz + rb * effile * Math.sin(u));
            }
        }
        double[] apex = mm(ox + ecartX, longueur + 0.4, oz + ecartZ);
        for (int r = 0; r < rangs; r++) {
            for (int i = 0; i < NU; i++) {
                int j = (i + 1) % NU;
                maillage.triangle(cle(r, i), p[r][i], cle(r + 1, i), p[r + 1][i], cle(r, j), p[r][j]);
                maillage.triangle(cle(r, j), p[r][j], cle(r + 1, i), p[r + 1][i], cle(r + 1, j), p[r + 1][j]);
            }
        }
        for (int i = 0; i < NU; i++) {
            int j = (i + 1) % NU;
            maillage.triangle(cle(rangs, i), p[rangs][i], cle(rangs + 1, 0), apex, cle(rangs, j), p[rangs][j]);
        }
        MeshView v = new MeshView(maillage.versMesh());
        v.setMaterial(m);
        return v;
    }

    /** Implant : vis en titane à la place des racines, avec son filetage. */
    private static Group implant(Gabarit g) {
        Group vis = new Group();
        PhongMaterial titane = materiau(CouleursDentaires.IMPLANT);
        titane.setSpecularColor(Color.gray(0.9));
        double longueur = g.racine() * 0.85 * ECHELLE;
        double rayon = g.a() * 0.36 * ECHELLE;
        Cylinder corps = new Cylinder(rayon, longueur);
        corps.setMaterial(titane);
        corps.setTranslateY(longueur / 2 - 2);
        vis.getChildren().add(corps);
        for (int k = 1; k < 9; k++) {
            Cylinder spire = new Cylinder(rayon * 1.18, longueur * 0.035);
            spire.setMaterial(titane);
            spire.setTranslateY(longueur * k / 9.5);
            vis.getChildren().add(spire);
        }
        return vis;
    }

    // ----- Outils

    static PhongMaterial materiau(java.awt.Color c) {
        PhongMaterial m = new PhongMaterial(fx(c));
        m.setSpecularColor(Color.gray(0.38));
        m.setSpecularPower(26);
        return m;
    }

    static Color fx(java.awt.Color c) {
        return Color.rgb(c.getRed(), c.getGreen(), c.getBlue());
    }

    /** Face portée par un nœud touché à la souris, ou null (racine, fond). */
    static Face faceDe(Node noeud) {
        return noeud != null && noeud.getUserData() instanceof Face f ? f : null;
    }

    private static double[] mm(double x, double y, double z) {
        return new double[] {x * ECHELLE, y * ECHELLE, z * ECHELLE};
    }

    private static long cle(int rangee, int colonne) {
        return (long) rangee * NU + colonne;
    }

    /**
     * Maillage d'une face en construction : les sommets partagés par plusieurs triangles ne sont stockés qu'une fois,
     * ce qui permet à JavaFX de lisser l'éclairage à l'intérieur de la face.
     */
    private static final class Maillage {
        private final Map<Long, Integer> indices = new HashMap<>();
        private final List<Float> points = new ArrayList<>();
        private final List<Integer> triangles = new ArrayList<>();

        void triangle(long c1, double[] p1, long c2, double[] p2, long c3, double[] p3) {
            triangles.add(sommet(c1, p1));
            triangles.add(sommet(c2, p2));
            triangles.add(sommet(c3, p3));
        }

        private int sommet(long cle, double[] p) {
            return indices.computeIfAbsent(cle, k -> {
                points.add((float) p[0]);
                points.add((float) p[1]);
                points.add((float) p[2]);
                return points.size() / 3 - 1;
            });
        }

        TriangleMesh versMesh() {
            TriangleMesh mesh = new TriangleMesh();
            float[] pts = new float[points.size()];
            for (int i = 0; i < pts.length; i++) {
                pts[i] = points.get(i);
            }
            mesh.getPoints().setAll(pts);
            mesh.getTexCoords().setAll(0, 0);
            int[] faces = new int[triangles.size() * 2];
            for (int i = 0; i < triangles.size(); i++) {
                faces[2 * i] = triangles.get(i);
                faces[2 * i + 1] = 0;
            }
            mesh.getFaces().setAll(faces);
            int[] lissage = new int[triangles.size() / 3];
            java.util.Arrays.fill(lissage, 1);
            mesh.getFaceSmoothingGroups().setAll(lissage);
            return mesh;
        }
    }
}
