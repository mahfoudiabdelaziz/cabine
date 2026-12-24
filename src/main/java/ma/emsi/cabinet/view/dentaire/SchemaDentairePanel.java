package ma.emsi.cabinet.view.dentaire;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Écran « Schéma dentaire » (Abdelaziz) : le médecin cherche un patient, voit ses 32 dents
 * et clique sur une dent pour l'ouvrir en 3D. Médecin uniquement.
 */
public class SchemaDentairePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SchemaDentaireController controller;
    private final OdontogrammeComponent odontogramme = new OdontogrammeComponent();
    private final JTextField recherche = new JTextField();
    private final JComboBox<PatientDentaireDto> patient = new JComboBox<>();
    private final JPanel resume = new JPanel(new WrapLayout(FlowLayout.RIGHT, 12, 2));
    private final JLabel message = Ui.message();
    private final Timer delaiRecherche;
    private boolean remplissage;

    public SchemaDentairePanel(SchemaDentaireController controller) {
        this.controller = controller;
        delaiRecherche = new Timer(300, e -> chercherPatients());
        delaiRecherche.setRepeats(false);
        setLayout(new BorderLayout(0, 14));
        setBackground(Charte.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        add(haut(), BorderLayout.NORTH);
        add(centre(), BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        odontogramme.setAuChoix(this::ouvrirDent);
    }

    private JPanel haut() {
        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = new JLabel("Schéma dentaire", Theme.symbol(Symbol.TOOTH, 26, Charte.PRIMAIRE), JLabel.LEFT);
        titre.setFont(Charte.gras(24));
        titre.setIconTextGap(10);
        JLabel detail = new JLabel("32 dents (numérotation FDI)  •  5 faces par dent  •  cliquez sur une dent pour "
                + "l'ouvrir en 3D  •  espace médecin");
        detail.setForeground(Charte.TEXTE_DOUX);
        titres.add(titre);
        titres.add(detail);
        haut.add(titres, BorderLayout.NORTH);

        PanneauCarte choix = new PanneauCarte(new BorderLayout(12, 0), 12);
        JPanel champs = new JPanel(new GridLayout(1, 2, 12, 0));
        champs.setOpaque(false);
        recherche.putClientProperty(ChampUI.INDICATION, "Rechercher un patient (nom, prénom, CIN ou téléphone)");
        recherche.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.SEARCH, 17, Charte.TEXTE_DOUX));
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                delaiRecherche.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                delaiRecherche.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                delaiRecherche.restart();
            }
        });
        patient.addActionListener(e -> {
            if (!remplissage) {
                chargerSchema();
            }
        });
        champs.add(recherche);
        champs.add(patient);
        choix.add(champs, BorderLayout.CENTER);
        haut.add(choix, BorderLayout.SOUTH);
        return haut;
    }

    private JPanel centre() {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(0, 10), 16);
        resume.setOpaque(false);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        JLabel vue = new JLabel("Vue du praticien, face au patient");
        vue.setFont(Charte.police(Font.BOLD, 14));
        vue.setForeground(Charte.TEXTE);
        entete.add(vue, BorderLayout.WEST);
        entete.add(resume, BorderLayout.CENTER);
        carte.add(entete, BorderLayout.NORTH);
        carte.add(odontogramme, BorderLayout.CENTER);
        carte.add(legende(), BorderLayout.SOUTH);
        return carte;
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
        JLabel l = new JLabel(texte, icone, JLabel.LEFT);
        l.setFont(Charte.police(Font.PLAIN, 12));
        l.setForeground(Charte.TEXTE_DOUX);
        l.setIconTextGap(6);
        return l;
    }

    /** Petite pastille de la légende, identique à celle dessinée à côté du numéro de la dent. */
    private static final class PastilleActes implements Icon {
        @Override
        public void paintIcon(java.awt.Component c, java.awt.Graphics g0, int x, int y) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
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

    // ----- Données

    /** Appelé par la fenêtre principale à chaque ouverture de l'écran. */
    public void recharger() {
        if (patient.getItemCount() == 0) {
            chercherPatients();
        } else {
            chargerSchema();
        }
    }

    private void chercherPatients() {
        String texte = recherche.getText();
        Ui.executer(null, message, () -> controller.patients(texte), this::afficherPatients);
    }

    private void afficherPatients(List<PatientDentaireDto> trouves) {
        Long avant = patient.getSelectedItem() instanceof PatientDentaireDto p ? p.id() : null;
        remplissage = true;
        patient.setModel(new DefaultComboBoxModel<>(trouves.toArray(new PatientDentaireDto[0])));
        for (PatientDentaireDto p : trouves) {
            if (avant != null && p.id() == avant) {
                patient.setSelectedItem(p);
            }
        }
        remplissage = false;
        if (trouves.isEmpty()) {
            message.setForeground(Charte.TEXTE_DOUX);
            message.setText("Aucun patient ne correspond à la recherche.");
        }
        chargerSchema();
    }

    private void chargerSchema() {
        if (!(patient.getSelectedItem() instanceof PatientDentaireDto p)) {
            odontogramme.setSchema(null);
            resume.removeAll();
            resume.revalidate();
            return;
        }
        Ui.executer(null, message, () -> controller.schema(p.id()), s -> {
            odontogramme.setSchema(s);
            afficherResume(s);
        });
    }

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
        String l = libelle.toLowerCase();
        return n + " " + (n > 1 && !l.startsWith("à ") ? l + "s" : l);
    }

    private void ouvrirDent(int numero, Face face) {
        if (!(patient.getSelectedItem() instanceof PatientDentaireDto p) || odontogramme.getSchema() == null) {
            return;
        }
        DentDto dent = odontogramme.getSchema().dent(numero);
        Dent3DDialog fenetre = new Dent3DDialog(SwingUtilities.getWindowAncestor(this), controller, p.id(),
                p.nomComplet(), dent, face, d -> {
                    odontogramme.remplacerDent(d);
                    afficherResume(odontogramme.getSchema());
                });
        fenetre.setVisible(true);
    }
}
