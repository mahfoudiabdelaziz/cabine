package ma.emsi.cabinet.view.dentaire;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.AmbientLight;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.view.langue.TraductionAutomatique;
import ma.emsi.cabinet.view.theme.Charte;

/**
 * Vue 3D d'une dent, en JavaFX, intégrée dans l'écran Swing par un {@link JFXPanel}.
 * Glisser fait tourner la dent, la molette zoome, un clic sur une face la sélectionne.
 *
 * <p>Deux fils d'exécution : Swing (EDT) et JavaFX. Tout ce qui touche la scène passe par
 * {@code Platform.runLater} ; les rappels vers l'écran Swing passent par {@code SwingUtilities.invokeLater}.</p>
 */
public class VueDent3D extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color FOND = Color.web("#EEF3F8");

    static {
        Platform.setImplicitExit(false);   // fermer la fenêtre 3D ne doit pas arrêter JavaFX pour les suivantes
    }

    private final transient JFXPanel panneau = new JFXPanel();
    private final transient Consumer<Face> auClic;
    private final transient Consumer<Face> auSurvol;

    // État JavaFX : lu et modifié uniquement sur le fil JavaFX
    private transient Group pivot;
    private transient Rotate rotationX;
    private transient Rotate rotationY;
    private transient PerspectiveCamera camera;
    private transient Map<Face, MeshView> faces = Map.of();
    private transient DentDto dent;
    private transient Face selection;
    private transient Face survol;
    private transient Timeline animation;
    private double distance = 700;
    private double distanceInitiale = 700;
    private double sourisX;
    private double sourisY;
    private boolean glisse;

    /**
     * @param auClic   face cliquée (appelé sur le fil Swing)
     * @param auSurvol face survolée, null en dehors de la couronne (appelé sur le fil Swing)
     */
    public VueDent3D(Consumer<Face> auClic, Consumer<Face> auSurvol) {
        super(new BorderLayout());
        this.auClic = auClic;
        this.auSurvol = auSurvol;
        setOpaque(false);
        putClientProperty(TraductionAutomatique.SENS_FIXE, Boolean.TRUE);   // la dent 3D garde son sens
        add(panneau, BorderLayout.CENTER);
        Platform.runLater(this::creerScene);
    }

    private void creerScene() {
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            SwingUtilities.invokeLater(this::afficherIndisponible);
            return;
        }
        rotationX = new Rotate(0, Rotate.X_AXIS);
        rotationY = new Rotate(0, Rotate.Y_AXIS);
        pivot = new Group();
        pivot.getTransforms().addAll(rotationX, rotationY);

        AmbientLight ambiante = new AmbientLight(Color.gray(0.40));
        PointLight principale = new PointLight(Color.gray(0.80));
        principale.setTranslateX(-450);
        principale.setTranslateY(-550);
        principale.setTranslateZ(-800);
        PointLight douce = new PointLight(Color.gray(0.30));
        douce.setTranslateX(600);
        douce.setTranslateY(250);
        douce.setTranslateZ(-300);
        Group monde = new Group(pivot, ambiante, principale, douce);

        camera = new PerspectiveCamera(true);
        camera.setFieldOfView(30);
        camera.setNearClip(1);
        camera.setFarClip(20000);
        camera.setTranslateZ(-distance);

        SubScene sousScene = new SubScene(monde, 400, 400, true, SceneAntialiasing.BALANCED);
        sousScene.setFill(FOND);
        sousScene.setCamera(camera);
        StackPane racine = new StackPane(sousScene);
        sousScene.widthProperty().bind(racine.widthProperty());
        sousScene.heightProperty().bind(racine.heightProperty());
        brancherSouris(sousScene);
        panneau.setScene(new Scene(racine, FOND));
        if (dent != null) {
            construire();
        }
    }

    private void afficherIndisponible() {
        removeAll();
        JLabel l = new JLabel("<html><center>La vue 3D n'est pas disponible sur ce poste (carte graphique).<br>"
                + "Utilisez les boutons des faces à droite.</center></html>", SwingConstants.CENTER);
        l.setFont(Charte.police(Font.PLAIN, 14));
        l.setForeground(Charte.TEXTE_DOUX);
        add(l, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void brancherSouris(SubScene s) {
        s.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
            glisse = false;
        });
        s.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            double dx = e.getSceneX() - sourisX;
            double dy = e.getSceneY() - sourisY;
            if (Math.abs(dx) + Math.abs(dy) > 3) {
                glisse = true;
            }
            arreterAnimation();
            rotationY.setAngle(rotationY.getAngle() - dx * 0.6);
            rotationX.setAngle(Math.max(-89, Math.min(89, rotationX.getAngle() + dy * 0.6)));
            sourisX = e.getSceneX();
            sourisY = e.getSceneY();
        });
        s.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (glisse) {
                return;
            }
            Face f = ModeleDent3D.faceDe(e.getPickResult().getIntersectedNode());
            if (f != null && dent != null && dent.etat().aDesFaces()) {
                selection = f;
                colorer();
                SwingUtilities.invokeLater(() -> auClic.accept(f));
            }
        });
        s.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            Face f = ModeleDent3D.faceDe(e.getPickResult().getIntersectedNode());
            s.setCursor(f == null ? Cursor.MOVE : Cursor.HAND);
            if (f != survol) {
                survol = f;
                colorer();
                SwingUtilities.invokeLater(() -> auSurvol.accept(f));
            }
        });
        s.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            if (survol != null) {
                survol = null;
                colorer();
                SwingUtilities.invokeLater(() -> auSurvol.accept(null));
            }
        });
        s.addEventHandler(ScrollEvent.SCROLL, e -> {
            double facteur = e.getDeltaY() > 0 ? 0.9 : 1.1;
            distance = Math.max(distanceInitiale * 0.45, Math.min(distanceInitiale * 2.2, distance * facteur));
            camera.setTranslateZ(-distance);
        });
    }

    // ----- Appels depuis l'écran Swing

    /** Affiche une autre dent (ou la même, rechargée) ; garde la face sélectionnée si elle existe. */
    public void afficher(DentDto nouvelle, Face faceChoisie) {
        Platform.runLater(() -> {
            boolean autreDent = dent == null || dent.numero() != nouvelle.numero()
                    || dent.etat() != nouvelle.etat();
            dent = nouvelle;
            selection = faceChoisie;
            if (pivot == null) {
                return;                         // la scène n'est pas encore prête : creerScene() construira
            }
            if (autreDent) {
                construire();
            } else {
                colorer();
            }
        });
    }

    /** Met en évidence une face choisie dans les boutons de l'écran. */
    public void selectionner(Face face) {
        Platform.runLater(() -> {
            selection = face;
            colorer();
        });
    }

    /** Tourne la dent pour montrer une face ; null : vue de trois quarts. */
    public void montrer(Face face) {
        Platform.runLater(() -> {
            if (dent == null || pivot == null) {
                return;
            }
            boolean haut = new Dent(dent.numero()).maxillaire();
            int mesial = GeometrieDent.coteEcranMesial(new Dent(dent.numero()));
            // un angle positif autour de y amène le côté droit (x positif) face à la caméra
            double[] angles = face == null ? new double[] {haut ? -22 : 22, 28 * mesial} : switch (face) {
                case VESTIBULAIRE -> new double[] {0, 0};
                case LINGUALE -> new double[] {0, 180};
                case MESIALE -> new double[] {0, 90 * mesial};
                case DISTALE -> new double[] {0, -90 * mesial};
                case OCCLUSALE -> new double[] {haut ? -68 : 68, 0};
            };
            tourner(angles[0], angles[1]);
        });
    }

    /** Libère la scène JavaFX quand la fenêtre se ferme. */
    public void liberer() {
        Platform.runLater(() -> {
            arreterAnimation();
            panneau.setScene(null);
        });
    }

    // ----- Fil JavaFX

    private void construire() {
        Dent d = new Dent(dent.numero());
        ModeleDent3D.Modele modele = ModeleDent3D.construire(d, dent.etat());
        faces = modele.faces();
        Group oriente = new Group(modele.noeud());
        if (d.maxillaire()) {                       // dents du haut : couronne vers le bas, racines vers le haut
            oriente.getTransforms().add(new Rotate(180, Rotate.Z_AXIS));
        }
        pivot.getChildren().setAll(oriente);
        distanceInitiale = modele.hauteur() / (2 * Math.tan(Math.toRadians(15))) * 1.18;
        distance = distanceInitiale;
        camera.setTranslateZ(-distance);
        survol = null;
        colorer();
        int mesial = GeometrieDent.coteEcranMesial(d);
        rotationX.setAngle(d.maxillaire() ? -22 : 22);
        rotationY.setAngle(28 * mesial);
    }

    /** Couleur de chaque face : son état ; les autres faces sont atténuées quand une face est sélectionnée. */
    private void colorer() {
        if (dent == null) {
            return;
        }
        for (Map.Entry<Face, MeshView> e : faces.entrySet()) {
            Face f = e.getKey();
            Color base = ModeleDent3D.fx(CouleursDentaires.face3D(dent.face(f).etat(), dent.etat()));
            Color c = base;
            if (dent.etat() != EtatDent.ABSENTE) {
                if (selection != null && f != selection) {
                    c = base.interpolate(Color.web("#B4BCC8"), 0.22);
                }
                if (f == survol) {
                    c = c.interpolate(Color.WHITE, 0.30);
                }
            }
            PhongMaterial m = (PhongMaterial) e.getValue().getMaterial();
            m.setDiffuseColor(c);
            m.setSpecularColor(f == selection ? Color.gray(0.75) : Color.gray(0.38));
        }
    }

    private void tourner(double x, double y) {
        arreterAnimation();
        double depart = rotationY.getAngle();
        double arrivee = depart + ((y - depart) % 360 + 540) % 360 - 180;   // plus court chemin
        animation = new Timeline(new KeyFrame(Duration.millis(420),
                new KeyValue(rotationX.angleProperty(), x, Interpolator.EASE_BOTH),
                new KeyValue(rotationY.angleProperty(), arrivee, Interpolator.EASE_BOTH)));
        animation.play();
    }

    private void arreterAnimation() {
        if (animation != null) {
            animation.stop();
            animation = null;
        }
    }
}
