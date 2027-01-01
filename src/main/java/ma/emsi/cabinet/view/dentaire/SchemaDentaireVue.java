package ma.emsi.cabinet.view.dentaire;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.BiConsumer;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.langue.Langue;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Schéma dentaire d'un patient, prêt à être placé dans un autre écran : compteurs, odontogramme et légende.
 * Utilisé par l'écran Consultations (onglet « Schéma dentaire » et choix de la dent d'un acte).
 * Par défaut, un clic sur une dent l'ouvre en 3D ; un autre écran peut remplacer cette action.
 */
public class SchemaDentaireVue extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SchemaDentaireController controller;
    private final OdontogrammeComponent odontogramme = new OdontogrammeComponent();
    private final JPanel resume = new JPanel(new WrapLayout(FlowLayout.RIGHT, 12, 2));
    private final JLabel message = Ui.message();
    private transient BiConsumer<Integer, Face> auChoix = this::ouvrirEn3D;
    private Long dossierAffiche;

    public SchemaDentaireVue(SchemaDentaireController controller, String consigne) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 8));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 4, 4, 4));
        resume.setOpaque(false);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        JLabel vue = new JLabel(consigne);
        vue.setFont(Charte.police(Font.BOLD, 14));
        vue.setForeground(Charte.TEXTE);
        entete.add(vue, BorderLayout.WEST);
        entete.add(resume, BorderLayout.CENTER);
        add(entete, BorderLayout.NORTH);
        add(odontogramme, BorderLayout.CENTER);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(legende(), BorderLayout.CENTER);
        bas.add(message, BorderLayout.SOUTH);
        add(bas, BorderLayout.SOUTH);
        odontogramme.setAuChoix((n, f) -> auChoix.accept(n, f));
    }

    /** Remplace l'action d'un clic sur une dent (par défaut : ouvrir la dent en 3D). */
    public void setAuChoix(BiConsumer<Integer, Face> action) {
        auChoix = action == null ? this::ouvrirEn3D : action;
    }

    /** Charge le schéma du patient de ce dossier médical (null : aucun patient). */
    public void afficherDossier(Long idDossier) {
        dossierAffiche = idDossier;
        if (idDossier == null) {
            odontogramme.setSchema(null);
            resume.removeAll();
            resume.revalidate();
            return;
        }
        Ui.executer(null, message, () -> controller.schemaDuDossier(idDossier), s -> {
            if (idDossier.equals(dossierAffiche)) {         // l'utilisateur n'a pas changé de patient entre-temps
                odontogramme.setSchema(s);
                afficherResume(s);
            }
        });
    }

    /** Recharge le patient affiché (après l'ajout d'un acte sur une dent, par exemple). */
    public void recharger() {
        afficherDossier(dossierAffiche);
    }

    private void ouvrirEn3D(int numero, Face face) {
        SchemaDentaireDto s = odontogramme.getSchema();
        if (s == null) {
            return;
        }
        DentDto dent = s.dent(numero);
        new Dent3DDialog(SwingUtilities.getWindowAncestor(this), controller, s.patient().id(),
                s.patient().nomComplet(), dent, face, d -> {
                    odontogramme.remplacerDent(d);
                    afficherResume(odontogramme.getSchema());
                }).setVisible(true);
    }

    // ----- Compteurs et légende

    /** Compteurs en haut du schéma : faces cariées, obturées… et dents absentes, couronnées… */
    private void afficherResume(SchemaDentaireDto s) {
        resume.removeAll();
        boolean vide = true;
        for (EtatFace e : EtatFace.values()) {
            long n = e == EtatFace.SAINE ? 0 : s.nombreDeFaces(e);
            if (n > 0) {
                resume.add(element(CarreCouleur.plein(CouleursDentaires.face(e)), nombre(n, e.libelle())));
                vide = false;
            }
        }
        for (EtatDent e : EtatDent.values()) {
            long n = e == EtatDent.PRESENTE ? 0 : s.nombreDeDents(e);
            Color c = CouleursDentaires.dent(e);
            if (n > 0) {
                resume.add(element(new CarreCouleur(14, Charte.SURFACE, c, true, e == EtatDent.ABSENTE),
                        nombre(n, e.libelle())));
                vide = false;
            }
        }
        if (vide) {
            resume.add(element(CarreCouleur.plein(CouleursDentaires.EMAIL), "Aucun constat : toutes les dents sont saines"));
        }
        resume.revalidate();
        resume.repaint();
    }

    /** « 1 carie », « 3 caries », « 2 à surveiller » (les expressions en « à » restent invariables). */
    static String nombre(long n, String libelle) {
        if (Traducteur.langue() != Langue.FRANCAIS) {             // anglais, arabe : « 2 caries », « 2 تسوس »
            return n + " " + Traducteur.t(libelle).toLowerCase(Traducteur.langue().locale());
        }
        String l = libelle.toLowerCase();
        return n + " " + (n > 1 && !l.startsWith("à ") ? l + "s" : l);
    }

    private static JPanel legende() {
        JPanel l = new JPanel(new WrapLayout(FlowLayout.LEFT, 14, 2));
        l.setOpaque(false);
        l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(8, -14, 0, 0)));
        l.add(titreLegende("Faces"));
        for (EtatFace e : EtatFace.values()) {
            l.add(element(CarreCouleur.plein(CouleursDentaires.face(e)), e.libelle()));
        }
        l.add(titreLegende("   Dents"));
        l.add(element(new CarreCouleur(14, Charte.SURFACE, CouleursDentaires.COURONNE, true, false), "Couronne"));
        l.add(element(new CarreCouleur(14, Charte.SURFACE, CouleursDentaires.IMPLANT, true, false), "Implant"));
        l.add(element(new CarreCouleur(14, Charte.SURFACE, CouleursDentaires.A_EXTRAIRE, true, false), "À extraire"));
        l.add(element(new CarreCouleur(14, Charte.SURFACE_ALTERNEE, CouleursDentaires.CONTOUR, false, true), "Absente"));
        l.add(element(new PastilleActes(), "Actes déjà réalisés"));
        return l;
    }

    private static JLabel titreLegende(String texte) {
        JLabel t = new JLabel(texte);
        t.setFont(Charte.police(Font.BOLD, 12));
        t.setForeground(Charte.TEXTE_MOYEN);
        return t;
    }

    private static JLabel element(Icon icone, String texte) {
        JLabel l = new JLabel(texte, icone, JLabel.LEADING);
        l.setFont(Charte.police(Font.PLAIN, 12));
        l.setForeground(Charte.TEXTE_DOUX);
        l.setIconTextGap(6);
        return l;
    }

    /** Petite pastille de la légende, identique à celle dessinée à côté du numéro de la dent. */
    private static final class PastilleActes implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Charte.PRIMAIRE);
            g.fillOval(x, y, 15, 15);
            g.setColor(Charte.TEXTE_INVERSE);
            g.setFont(Charte.police(Font.BOLD, 10));
            g.drawString("n", x + 5, y + 11);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 15;
        }

        @Override
        public int getIconHeight() {
            return 15;
        }
    }
}
