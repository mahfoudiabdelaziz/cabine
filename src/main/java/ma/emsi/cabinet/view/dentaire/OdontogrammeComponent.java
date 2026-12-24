package ma.emsi.cabinet.view.dentaire;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import javax.swing.JComponent;

import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.FaceDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.TypeDent;
import ma.emsi.cabinet.view.dentaire.GeometrieDent.Zone;
import ma.emsi.cabinet.view.langue.TraductionAutomatique;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.theme.Charte;

/**
 * Schéma dentaire 2D (odontogramme) : les 32 dents vues par le praticien face au patient.
 * Chaque dent est dessinée avec sa silhouette (couronne et racines) et un carré à cinq zones, une par face,
 * coloré selon le constat du médecin. Un clic (ou Entrée au clavier) sur une dent prévient l'écran,
 * qui ouvre la vue 3D ; un clic sur une zone précise ouvre directement cette face.
 */
public class OdontogrammeComponent extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int MARGE = 24;
    private static final int MILIEU = 22;
    private static final int ECART_ARCADES = 46;
    private static final int HAUTEUR_NUMERO = 18;

    private transient SchemaDentaireDto schema;
    private transient BiConsumer<Integer, Face> auChoix = (d, f) -> { };
    private transient List<Cellule> cellules = List.of();
    private Integer selection;
    private Integer survolDent;
    private transient Face survolFace;

    /** Position calculée d'une dent : colonne complète, silhouette et carré des faces. */
    private record Cellule(Dent dent, Rectangle2D colonne, Rectangle2D silhouette, Rectangle2D carre) {
    }

    public OdontogrammeComponent() {
        setOpaque(false);
        setFocusable(true);
        setToolTipText("");
        putClientProperty(TraductionAutomatique.SENS_FIXE, Boolean.TRUE);   // schéma dentaire : jamais en miroir
        setPreferredSize(new Dimension(1060, 380));
        setMinimumSize(new Dimension(760, 320));
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                survoler(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                survolDent = null;
                survolFace = null;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                requestFocusInWindow();
                Cellule c = celluleA(e.getPoint());
                if (c != null && schema != null) {
                    selection = c.dent().numero();
                    choisir(c.dent().numero(), faceA(c, e.getPoint()));
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                clavier(e);
            }
        });
    }

    /** Affiche le schéma d'un patient (null : aucun patient choisi). */
    public void setSchema(SchemaDentaireDto schema) {
        boolean autrePatient = schema == null || this.schema == null
                || this.schema.patient().id() != schema.patient().id();
        this.schema = schema;
        if (autrePatient) {
            selection = null;                       // la dent choisie ne concerne que le patient précédent
        }
        repaint();
    }

    /** Remplace une dent après une modification, sans recharger tout le schéma. */
    public void remplacerDent(DentDto dent) {
        if (schema == null) {
            return;
        }
        List<DentDto> dents = new ArrayList<>(schema.dents());
        dents.replaceAll(d -> d.numero() == dent.numero() ? dent : d);
        schema = new SchemaDentaireDto(schema.patient(), dents);
        repaint();
    }

    /** Schéma affiché, à jour des modifications faites dans la vue 3D (null : aucun patient). */
    public SchemaDentaireDto getSchema() {
        return schema;
    }

    public void setSelection(Integer numero) {
        selection = numero;
        repaint();
    }

    /** Action lancée quand le médecin choisit une dent ; la face est null s'il a cliqué sur la silhouette. */
    public void setAuChoix(BiConsumer<Integer, Face> action) {
        auChoix = action == null ? (d, f) -> { } : action;
    }

    /** Même effet qu'un clic sur la dent (utilisé par le clavier). */
    public void choisir(int numero, Face face) {
        if (schema != null && Dent.valide(numero)) {
            selection = numero;
            repaint();
            auChoix.accept(numero, face);
        }
    }

    // ----- Disposition

    private void disposer() {
        double largeur = getWidth() - 2.0 * MARGE - MILIEU;
        double cw = largeur / 16;
        double g = Math.max(24, Math.min(cw * 0.76, 56));
        double sh = g * 1.35;
        double hauteurArcade = HAUTEUR_NUMERO + 4 + sh + 6 + g;
        double total = 2 * hauteurArcade + ECART_ARCADES;
        double y0 = Math.max(10, (getHeight() - total) / 2);
        List<Cellule> liste = new ArrayList<>(32);
        for (int arcade = 0; arcade < 2; arcade++) {
            List<Dent> dents = arcade == 0 ? Dent.arcadeSuperieure() : Dent.arcadeInferieure();
            double haut = y0 + arcade * (hauteurArcade + ECART_ARCADES);
            for (int k = 0; k < 16; k++) {
                double x = MARGE + k * cw + (k >= 8 ? MILIEU : 0);
                double gx = x + (cw - g) / 2;
                Rectangle2D colonne = new Rectangle2D.Double(x + 1, haut - 4, cw - 2, hauteurArcade + 8);
                Rectangle2D silhouette;
                Rectangle2D carre;
                double sw = g * 0.86;
                double sx = x + (cw - sw) / 2;
                if (arcade == 0) {
                    silhouette = new Rectangle2D.Double(sx, haut + HAUTEUR_NUMERO + 4, sw, sh);
                    carre = new Rectangle2D.Double(gx, silhouette.getMaxY() + 6, g, g);
                } else {
                    carre = new Rectangle2D.Double(gx, haut, g, g);
                    silhouette = new Rectangle2D.Double(sx, carre.getMaxY() + 6, sw, sh);
                }
                liste.add(new Cellule(dents.get(k), colonne, silhouette, carre));
            }
        }
        cellules = liste;
    }

    private Cellule celluleA(Point p) {
        for (Cellule c : cellules) {
            if (c.colonne().contains(p)) {
                return c;
            }
        }
        return null;
    }

    private static Face faceA(Cellule c, Point p) {
        Zone z = GeometrieDent.zoneA(p.x - c.carre().getX(), p.y - c.carre().getY(), c.carre().getWidth());
        return z == null ? null : GeometrieDent.faceDeZone(z, c.dent());
    }

    private void survoler(Point p) {
        Cellule c = schema == null ? null : celluleA(p);
        Integer dent = c == null ? null : c.dent().numero();
        Face face = c == null ? null : faceA(c, p);
        setCursor(Cursor.getPredefinedCursor(c == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
        if (!java.util.Objects.equals(dent, survolDent) || face != survolFace) {
            survolDent = dent;
            survolFace = face;
            repaint();
        }
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        Cellule c = schema == null ? null : celluleA(e.getPoint());
        if (c == null) {
            return null;
        }
        DentDto d = schema.dent(c.dent().numero());
        // chaque morceau passe par le Traducteur : l'infobulle est construite à la demande, pas par un JLabel
        StringBuilder s = new StringBuilder("<html><b>").append(d.numero()).append("</b> · ").append(Traducteur.t(d.nom()));
        if (d.etat() != EtatDent.PRESENTE) {
            s.append("<br>").append(Traducteur.t("État : " + d.etat().libelle()));
        }
        Face f = faceA(c, e.getPoint());
        if (f != null && d.etat().aDesFaces()) {
            FaceDto fd = d.face(f);
            s.append("<br>").append(Traducteur.t("Face " + fd.libelle().toLowerCase() + " : " + fd.etat().libelle()));
        }
        if (d.nombreActes() > 0) {
            s.append("<br>").append(Traducteur.t(d.nombreActes() + " acte(s) réalisé(s)"));
        }
        return s.append("<br><i>").append(Traducteur.t("Cliquez pour ouvrir la dent en 3D")).append("</i></html>").toString();
    }

    private void clavier(KeyEvent e) {
        if (schema == null) {
            return;
        }
        List<Dent> haut = Dent.arcadeSuperieure();
        List<Dent> bas = Dent.arcadeInferieure();
        int numero = selection == null ? 11 : selection;
        Dent d = new Dent(numero);
        List<Dent> arcade = d.maxillaire() ? haut : bas;
        int k = arcade.indexOf(d);
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT -> numero = arcade.get(Math.max(0, k - 1)).numero();
            case KeyEvent.VK_RIGHT -> numero = arcade.get(Math.min(15, k + 1)).numero();
            case KeyEvent.VK_UP -> numero = haut.get(k).numero();
            case KeyEvent.VK_DOWN -> numero = bas.get(k).numero();
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                choisir(numero, null);
                return;
            }
            default -> {
                return;
            }
        }
        selection = numero;
        repaint();
    }

    // ----- Dessin

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        disposer();
        if (schema == null) {
            g.setColor(Charte.TEXTE_DOUX);
            g.setFont(Charte.police(Font.PLAIN, 15));
            String t = Traducteur.t("Choisissez un patient pour afficher son schéma dentaire.");
            FontMetrics fm = g.getFontMetrics();
            g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, getHeight() / 2);
            g.dispose();
            return;
        }
        reperes(g);
        for (Cellule c : cellules) {
            dessinerDent(g, c, schema.dent(c.dent().numero()));
        }
        g.dispose();
    }

    /** Lignes médianes et rappels d'orientation (droite / gauche du patient, haut / bas). */
    private void reperes(Graphics2D g) {
        Cellule h11 = cellules.get(7);
        Cellule h21 = cellules.get(8);
        Cellule b41 = cellules.get(23);
        double xm = (h11.colonne().getMaxX() + h21.colonne().getX()) / 2;
        double yHaut = h11.colonne().getY();
        double yBas = b41.colonne().getMaxY();
        double yMilieu = (h11.colonne().getMaxY() + b41.colonne().getY()) / 2;
        g.setColor(Charte.BORDURE);
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {5, 5}, 0));
        g.draw(new Line2D.Double(xm, yHaut, xm, yBas));
        g.draw(new Line2D.Double(MARGE, yMilieu, getWidth() - MARGE, yMilieu));
        g.setFont(Charte.police(Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Charte.TEXTE_DOUX);
        String droite = Traducteur.t("DROITE DU PATIENT");
        String gauche = Traducteur.t("GAUCHE DU PATIENT");
        int yt = (int) yMilieu - 6;
        int yb = (int) yMilieu + 4 + fm.getAscent();
        g.drawString(Traducteur.t("MAXILLAIRE (HAUT)"), MARGE, yt);
        g.drawString(Traducteur.t("MANDIBULE (BAS)"), MARGE, yb);
        g.drawString(droite, (int) xm - 14 - fm.stringWidth(droite), yb);
        g.drawString(gauche, (int) xm + 14, yb);
    }

    private void dessinerDent(Graphics2D g, Cellule c, DentDto d) {
        boolean choisie = selection != null && selection == d.numero();
        boolean survolee = survolDent != null && survolDent == d.numero();
        if (choisie || survolee) {
            g.setColor(choisie ? Charte.PRIMAIRE_DOUX : Charte.SURVOL);
            g.fill(new RoundRectangle2D.Double(c.colonne().getX(), c.colonne().getY(), c.colonne().getWidth(),
                    c.colonne().getHeight(), 12, 12));
            if (choisie && isFocusOwner()) {
                g.setColor(Charte.PRIMAIRE);
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new RoundRectangle2D.Double(c.colonne().getX(), c.colonne().getY(), c.colonne().getWidth(),
                        c.colonne().getHeight(), 12, 12));
            }
        }
        numero(g, c, d, choisie);
        silhouette(g, c, d);
        carre(g, c, d, survolee ? survolFace : null);
    }

    private void numero(Graphics2D g, Cellule c, DentDto d, boolean choisie) {
        g.setFont(Charte.police(Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        String n = String.valueOf(d.numero());
        double y = c.dent().maxillaire() ? c.colonne().getY() + 4 + fm.getAscent()
                : c.colonne().getMaxY() - 6;
        double x = c.colonne().getCenterX() - fm.stringWidth(n) / 2.0;
        g.setColor(choisie ? Charte.PRIMAIRE : Charte.TEXTE);
        g.drawString(n, (float) x, (float) y);
        if (d.nombreActes() > 0) {                       // pastille : actes déjà réalisés sur la dent
            double r = 7.5;
            double bx = x + fm.stringWidth(n) + 3;
            double by = y - fm.getAscent() + 1;
            g.setColor(Charte.PRIMAIRE);
            g.fill(new Ellipse2D.Double(bx, by, 2 * r, 2 * r));
            g.setColor(Charte.TEXTE_INVERSE);
            g.setFont(Charte.police(Font.BOLD, 10));
            FontMetrics f2 = g.getFontMetrics();
            String a = String.valueOf(d.nombreActes());
            g.drawString(a, (float) (bx + r - f2.stringWidth(a) / 2.0), (float) (by + r + f2.getAscent() / 2.0 - 1.5));
        }
    }

    /** Silhouette vue de face (côté vestibulaire) : couronne et racines, retournée pour les dents du haut. */
    private static void silhouette(Graphics2D g, Cellule c, DentDto d) {
        Rectangle2D b = c.silhouette();
        AffineTransform t = new AffineTransform();
        t.translate(b.getX(), b.getY());
        if (c.dent().maxillaire()) {                     // racines vers le haut
            t.translate(0, b.getHeight());
            t.scale(b.getWidth(), -b.getHeight());
        } else {
            t.scale(b.getWidth(), b.getHeight());
        }
        double largeur = largeurCouronne(c.dent());
        Shape couronne = t.createTransformedShape(couronne(c.dent().type(), largeur));
        Shape racines = t.createTransformedShape(racines(c.dent(), largeur));
        Color contour = CouleursDentaires.CONTOUR;
        switch (d.etat()) {
            case ABSENTE -> {
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1,
                        new float[] {3, 3}, 0));
                g.setColor(CouleursDentaires.ABSENTE);
                g.draw(couronne);
                g.draw(racines);
                return;
            }
            case IMPLANT -> {
                Shape vis = t.createTransformedShape(new Rectangle2D.Double(0.36, 0.46, 0.28, 0.5));
                g.setColor(CouleursDentaires.IMPLANT);
                g.fill(vis);
                g.setColor(Charte.TEXTE_INVERSE);
                g.setStroke(new BasicStroke(1f));
                for (double y = 0.52; y < 0.95; y += 0.08) {          // filetage de la vis
                    g.draw(t.createTransformedShape(new Line2D.Double(0.36, y, 0.64, y + 0.04)));
                }
                g.setColor(CouleursDentaires.EMAIL);
                g.fill(couronne);
                g.setColor(contour);
                g.setStroke(new BasicStroke(1f));
                g.draw(couronne);
                return;
            }
            default -> {
                g.setColor(CouleursDentaires.RACINE);
                g.fill(racines);
                g.setColor(contour);
                g.setStroke(new BasicStroke(1f));
                g.draw(racines);
                g.setColor(d.etat() == EtatDent.COURONNE ? CouleursDentaires.COURONNE : CouleursDentaires.EMAIL);
                g.fill(couronne);
                boolean extraire = d.etat() == EtatDent.A_EXTRAIRE;
                g.setColor(extraire ? CouleursDentaires.A_EXTRAIRE : contour);
                g.setStroke(new BasicStroke(extraire ? 2f : 1f));
                g.draw(couronne);
                if (extraire) {
                    g.draw(racines);
                }
            }
        }
    }

    private static double largeurCouronne(Dent d) {
        return switch (d.type()) {
            case MOLAIRE -> d.position() == 8 ? 0.84 : 0.92;
            case PREMOLAIRE -> 0.72;
            case CANINE -> 0.66;
            case INCISIVE -> d.position() == 1 ? (d.maxillaire() ? 0.70 : 0.56) : (d.maxillaire() ? 0.58 : 0.54);
        };
    }

    /** Couronne dans une boîte 1 × 1, couronne en haut (y de 0 à 0,45), vue de face. */
    private static Shape couronne(TypeDent type, double w) {
        double g = 0.5 - w / 2;
        double d = 0.5 + w / 2;
        Path2D p = new Path2D.Double();
        p.moveTo(g + 0.03, 0.44);
        switch (type) {
            case MOLAIRE -> {
                p.curveTo(g - 0.03, 0.32, g - 0.02, 0.14, g + 0.02, 0.10);
                p.quadTo(g + w * 0.25, -0.02, 0.5, 0.07);
                p.quadTo(d - w * 0.25, -0.02, d - 0.02, 0.10);
                p.curveTo(d + 0.02, 0.14, d + 0.03, 0.32, d - 0.03, 0.44);
            }
            case PREMOLAIRE -> {
                p.curveTo(g - 0.03, 0.30, g, 0.12, g + 0.08, 0.07);
                p.quadTo(0.5, -0.06, d - 0.08, 0.07);
                p.curveTo(d, 0.12, d + 0.03, 0.30, d - 0.03, 0.44);
            }
            case CANINE -> {
                p.curveTo(g - 0.03, 0.30, g + 0.02, 0.15, g + 0.12, 0.10);
                p.lineTo(0.5, -0.01);
                p.lineTo(d - 0.12, 0.10);
                p.curveTo(d - 0.02, 0.15, d + 0.03, 0.30, d - 0.03, 0.44);
            }
            case INCISIVE -> {
                p.curveTo(g - 0.02, 0.30, g - 0.01, 0.08, g + 0.03, 0.02);
                p.quadTo(0.5, -0.01, d - 0.03, 0.02);
                p.curveTo(d + 0.01, 0.08, d + 0.02, 0.30, d - 0.03, 0.44);
            }
        }
        p.quadTo(0.5, 0.49, g + 0.03, 0.44);
        p.closePath();
        return p;
    }

    /** Racines dans la même boîte : une, deux (molaires du bas) ou trois (molaires du haut). */
    private static Shape racines(Dent dent, double w) {
        Path2D p = new Path2D.Double();
        int n = dent.type().racines(dent.maxillaire());
        if (n == 1) {
            racine(p, 0.5, w * 0.62, 0.5, dent.type() == TypeDent.CANINE ? 1.0 : 0.96);
        } else if (n == 2) {
            racine(p, 0.5 - w * 0.22, w * 0.36, 0.5 - w * 0.30, 0.95);
            racine(p, 0.5 + w * 0.22, w * 0.36, 0.5 + w * 0.30, 0.95);
        } else {
            racine(p, 0.5 - w * 0.28, w * 0.28, 0.5 - w * 0.38, 0.92);
            racine(p, 0.5, w * 0.30, 0.5, 0.97);
            racine(p, 0.5 + w * 0.28, w * 0.28, 0.5 + w * 0.38, 0.92);
        }
        return p;
    }

    private static void racine(Path2D p, double cx, double largeur, double apexX, double apexY) {
        double g = cx - largeur / 2;
        double d = cx + largeur / 2;
        p.moveTo(g, 0.40);
        p.curveTo(g, 0.62, apexX - 0.04, apexY - 0.12, apexX, apexY);
        p.curveTo(apexX + 0.04, apexY - 0.12, d, 0.62, d, 0.40);
        p.closePath();
    }

    /** Carré à cinq zones : une couleur par face ; la zone survolée est soulignée. */
    private static void carre(Graphics2D g, Cellule c, DentDto d, Face survol) {
        Rectangle2D r = c.carre();
        double x = r.getX();
        double y = r.getY();
        double t = r.getWidth();
        boolean absente = d.etat() == EtatDent.ABSENTE;
        Shape fond = new RoundRectangle2D.Double(x, y, t, t, 6, 6);
        g.setColor(Charte.SURFACE);
        g.fill(fond);
        for (Zone z : Zone.values()) {
            Shape s = formeZone(z, r);
            Face f = GeometrieDent.faceDeZone(z, c.dent());
            EtatFace etat = d.face(f).etat();
            g.setColor(absente ? Charte.SURFACE_ALTERNEE : CouleursDentaires.face(etat));
            g.fill(s);
            g.setColor(CouleursDentaires.CONTOUR);
            g.setStroke(new BasicStroke(0.9f));
            g.draw(s);
        }
        if (survol != null && !absente) {
            Shape s = formeZone(GeometrieDent.zoneDeFace(survol, c.dent()), r);
            g.setColor(Charte.PRIMAIRE);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(s);
        }
        Color bord = CouleursDentaires.dent(d.etat());
        g.setColor(bord == null ? CouleursDentaires.CONTOUR : bord);
        g.setStroke(new BasicStroke(bord == null ? 1.1f : 2.2f));
        g.draw(fond);
        if (absente) {                                   // dent absente : croix
            g.setColor(CouleursDentaires.CONTOUR);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(x + 5, y + 5, x + t - 5, y + t - 5));
            g.draw(new Line2D.Double(x + t - 5, y + 5, x + 5, y + t - 5));
        }
    }

    /** Forme d'une zone : trapèze entre le bord du carré et le carré central, ou carré central. */
    static Shape formeZone(Zone z, Rectangle2D r) {
        double x = r.getX();
        double y = r.getY();
        double t = r.getWidth();
        double a = t * GeometrieDent.CENTRE_DEBUT;
        double b = t * GeometrieDent.CENTRE_FIN;
        return switch (z) {
            case HAUT -> polygone(x, y, new double[] {0, t, b, a}, new double[] {0, 0, a, a});
            case BAS -> polygone(x, y, new double[] {0, t, b, a}, new double[] {t, t, b, b});
            case GAUCHE -> polygone(x, y, new double[] {0, a, a, 0}, new double[] {0, a, b, t});
            case DROITE -> polygone(x, y, new double[] {t, b, b, t}, new double[] {0, a, b, t});
            case CENTRE -> new Rectangle2D.Double(x + a, y + a, b - a, b - a);
        };
    }

    private static Shape polygone(double ox, double oy, double[] xs, double[] ys) {
        Path2D p = new Path2D.Double();
        p.moveTo(ox + xs[0], oy + ys[0]);
        for (int i = 1; i < xs.length; i++) {
            p.lineTo(ox + xs[i], oy + ys[i]);
        }
        p.closePath();
        return p;
    }
}
