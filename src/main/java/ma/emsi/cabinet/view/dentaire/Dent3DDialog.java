package ma.emsi.cabinet.view.dentaire;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

import ma.emsi.cabinet.controller.dentaire.SchemaDentaireController;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.FaceDto;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.service.impl.dentaire.SchemaDentaireServiceImpl;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.dentaire.ActeDentTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Fenêtre d'une dent : la dent en 3D à gauche (tourner, zoomer, cliquer sur une face),
 * et à droite l'état de la dent, l'état de la face choisie et l'historique des actes.
 */
public class Dent3DDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String RAPPEL_REMARQUE =
            "Remarque facultative, " + SchemaDentaireServiceImpl.REMARQUE_MAX + " caractères au plus.";

    private final transient SchemaDentaireController controller;
    private final long idPatient;
    private final transient Consumer<DentDto> apresModification;
    private final transient Dent numero;
    private transient DentDto dent;
    private transient Face faceChoisie;
    private transient VueDent3D vue;

    private final JComboBox<EtatDent> etatDent = new JComboBox<>(EtatDent.values());
    private final JTextField remarqueDent = new JTextField();
    private final JButton enregistrerDent = Ui.bouton("Enregistrer l'état");
    private final JLabel infoDent = petit(" ");
    private final Map<Face, JToggleButton> boutonsFaces = new EnumMap<>(Face.class);
    private final ButtonGroup groupeFaces = new ButtonGroup();
    private final JLabel titreFace = new JLabel(" ");
    private final JComboBox<EtatFace> etatFace = new JComboBox<>(EtatFace.values());
    private final JTextField remarqueFace = new JTextField();
    private final JButton enregistrerFace = Ui.bouton("Enregistrer la face");
    private final JLabel infoFace = petit(" ");
    private final ActeDentTableModel actes = new ActeDentTableModel();
    private final JLabel totalActes = petit(" ");
    private final JLabel survol = new JLabel(" ");
    private final JLabel message = Ui.message();

    /**
     * @param face face à ouvrir directement (clic sur une zone du schéma 2D), ou null
     * @param apresModification appelé avec la dent à jour après chaque enregistrement
     */
    public Dent3DDialog(Window parent, SchemaDentaireController controller, long idPatient, String nomPatient,
                        DentDto dent, Face face, Consumer<DentDto> apresModification) {
        super(parent, "Dent " + dent.numero() + " – " + dent.nom(), ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.idPatient = idPatient;
        this.apresModification = apresModification;
        this.numero = new Dent(dent.numero());
        this.dent = dent;

        JPanel contenu = new JPanel(new BorderLayout(18, 0));
        contenu.setBackground(Charte.FOND);
        contenu.setBorder(BorderFactory.createEmptyBorder(18, 20, 12, 20));
        contenu.add(gauche(), BorderLayout.CENTER);
        contenu.add(droite(nomPatient), BorderLayout.EAST);

        JButton fermer = Ui.boutonSecondaire("Fermer");
        fermer.addActionListener(e -> dispose());
        JPanel bas = new JPanel(new BorderLayout());
        bas.setBackground(Charte.SURFACE);
        bas.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)));
        bas.add(message, BorderLayout.CENTER);
        bas.add(fermer, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(contenu, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        setSize(new Dimension(1200, 780));
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(parent);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (vue != null) {
                    vue.liberer();
                }
            }
        });

        afficherDent();
        choisirFace(face != null ? face : premiereFaceANoter(dent), false);
        if (vue != null) {
            vue.afficher(dent, faceChoisie);
            if (face != null) {
                vue.montrer(face);                    // face cliquée dans le schéma : la tourner vers le médecin
            }
        }
        chargerHistorique();
    }

    // ----- Construction

    private JComponent gauche() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);

        JPanel vues = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 4));
        vues.setOpaque(false);
        vues.setBorder(BorderFactory.createEmptyBorder(0, -6, 0, 0));
        JLabel voir = petit("Montrer la face :");
        voir.setFont(Charte.police(Font.BOLD, 13));
        vues.add(voir);
        for (Face f : Face.values()) {
            JButton b = Ui.boutonSecondaire(f.libelle(numero));
            b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
            b.setToolTipText("Tourner la dent pour voir la face " + f.libelle(numero).toLowerCase());
            b.addActionListener(e -> montrer(f));
            vues.add(b);
        }
        JButton troisQuarts = Ui.boutonSecondaire("Vue 3/4");
        troisQuarts.addActionListener(e -> montrer(null));
        vues.add(troisQuarts);
        p.add(vues, BorderLayout.NORTH);

        PanneauCarte cadre = new PanneauCarte(new BorderLayout(), 0);
        cadre.setPreferredSize(new Dimension(620, 560));
        try {
            vue = new VueDent3D(f -> choisirFace(f, true), this::afficherSurvol);
            cadre.add(vue, BorderLayout.CENTER);
        } catch (LinkageError | RuntimeException e) {   // JavaFX absent ou impossible à démarrer
            vue = null;
            JLabel l = new JLabel("<html><center>Vue 3D indisponible sur ce poste.<br>"
                    + "Choisissez la face avec les boutons à droite.</center></html>", SwingConstants.CENTER);
            l.setForeground(Charte.TEXTE_DOUX);
            cadre.add(l, BorderLayout.CENTER);
        }
        p.add(cadre, BorderLayout.CENTER);

        JPanel aide = new JPanel(new BorderLayout());
        aide.setOpaque(false);
        aide.add(petit("Glissez pour tourner  •  molette pour zoomer  •  cliquez sur une face pour la noter"),
                BorderLayout.WEST);
        survol.setFont(Charte.police(Font.BOLD, 13));
        survol.setForeground(Charte.PRIMAIRE);
        aide.add(survol, BorderLayout.EAST);
        p.add(aide, BorderLayout.SOUTH);
        return p;
    }

    private JComponent droite(String nomPatient) {
        PanneauDefilant colonne = new PanneauDefilant();      // suit la largeur visible : pas de défilement horizontal
        colonne.setOpaque(false);
        colonne.setLayout(new BoxLayout(colonne, BoxLayout.Y_AXIS));

        JLabel titre = new JLabel("Dent " + numero.numero());
        titre.setFont(Charte.gras(26));
        titre.setForeground(Charte.TEXTE);
        JLabel nom = new JLabel(numero.nom());
        nom.setFont(Charte.police(Font.BOLD, 14));
        nom.setForeground(Charte.TEXTE_MOYEN);
        JLabel patient = petit("Patient : " + nomPatient);
        colonne.add(aGauche(titre));
        colonne.add(aGauche(nom));
        colonne.add(aGauche(patient));
        colonne.add(Box.createVerticalStrut(12));

        PanneauCarte carteDent = carte("État de la dent");
        etatDent.setRenderer(rendu());
        remarqueDent.putClientProperty(ChampUI.INDICATION, "Remarque (facultative)");
        remarqueDent.setToolTipText(RAPPEL_REMARQUE);
        enregistrerDent.setIcon(Theme.symbol(Symbol.SAVE, 16, Charte.TEXTE_INVERSE));
        enregistrerDent.addActionListener(e -> enregistrerEtatDent());
        ligne(carteDent, etatDent);
        ligne(carteDent, remarqueDent);
        ligne(carteDent, enregistrerDent);
        ligne(carteDent, infoDent);
        colonne.add(carteDent);
        colonne.add(Box.createVerticalStrut(12));

        PanneauCarte carteFaces = carte("Faces de la dent");
        JPanel grille = new JPanel(new GridLayout(0, 2, 6, 6));
        grille.setOpaque(false);
        for (Face f : Face.values()) {
            JToggleButton b = new JToggleButton();
            b.setHorizontalAlignment(SwingConstants.LEADING);
            b.setFont(Charte.police(Font.PLAIN, 13));
            b.setFocusPainted(false);
            b.addActionListener(e -> choisirFace(f, false));
            boutonsFaces.put(f, b);
            groupeFaces.add(b);
            grille.add(b);
        }
        ligne(carteFaces, grille);
        titreFace.setFont(Charte.police(Font.BOLD, 14));
        titreFace.setForeground(Charte.TEXTE);
        ligne(carteFaces, titreFace);
        etatFace.setRenderer(rendu());
        remarqueFace.putClientProperty(ChampUI.INDICATION, "Remarque (facultative)");
        remarqueFace.setToolTipText(RAPPEL_REMARQUE);
        enregistrerFace.setIcon(Theme.symbol(Symbol.SAVE, 16, Charte.TEXTE_INVERSE));
        enregistrerFace.addActionListener(e -> enregistrerEtatFace());
        ligne(carteFaces, etatFace);
        ligne(carteFaces, remarqueFace);
        ligne(carteFaces, enregistrerFace);
        ligne(carteFaces, infoFace);
        colonne.add(carteFaces);
        colonne.add(Box.createVerticalStrut(12));

        PanneauCarte carteActes = carte("Actes réalisés sur cette dent");
        JTable table = new JTable(actes);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(82);
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        JScrollPane defilement = new JScrollPane(table);
        defilement.setPreferredSize(new Dimension(360, 118));
        ligne(carteActes, defilement);
        ligne(carteActes, totalActes);
        colonne.add(carteActes);

        JScrollPane enveloppe = new JScrollPane(colonne);
        enveloppe.setBorder(BorderFactory.createEmptyBorder());
        enveloppe.setOpaque(false);
        enveloppe.getViewport().setOpaque(false);
        enveloppe.getVerticalScrollBar().setUnitIncrement(16);
        enveloppe.setPreferredSize(new Dimension(410, 600));
        return enveloppe;
    }

    private static PanneauCarte carte(String titre) {
        PanneauCarte c = new PanneauCarte(null, 16);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(titre);
        t.setFont(Charte.police(Font.BOLD, 15));
        t.setForeground(Charte.TEXTE);
        c.add(aGauche(t));
        c.add(Box.createVerticalStrut(8));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static void ligne(JComponent carte, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + (c instanceof JScrollPane ? 0 : 4)));
        carte.add(c);
        carte.add(Box.createVerticalStrut(6));
    }

    private static JComponent aGauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JLabel petit(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.PLAIN, 12));
        l.setForeground(Charte.TEXTE_DOUX);
        return l;
    }

    /** Liste déroulante des états : libellé et carré de couleur. */
    private static DefaultListCellRenderer rendu() {
        return new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur, int index, boolean choisi,
                                                          boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, choisi, focus);
                if (valeur instanceof EtatFace e) {
                    setIcon(CarreCouleur.plein(CouleursDentaires.face(e)));
                } else if (valeur instanceof EtatDent e) {
                    java.awt.Color c = CouleursDentaires.dent(e);
                    setIcon(new CarreCouleur(14, Charte.SURFACE, c == null ? CouleursDentaires.CONTOUR : c, c != null,
                            e == EtatDent.ABSENTE));
                }
                setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                return this;
            }
        };
    }

    // ----- Affichage

    private void afficherDent() {
        etatDent.setSelectedItem(dent.etat());
        remarqueDent.setText(dent.remarque() == null ? "" : dent.remarque());
        infoDent.setText(dent.majLe() == null ? "Jamais modifié : dent présente par défaut."
                : "Modifié le " + horodatage(dent.majLe()) + " par " + dent.medecin());
        boolean faces = dent.etat().aDesFaces();
        for (Face f : Face.values()) {
            FaceDto fd = dent.face(f);
            JToggleButton b = boutonsFaces.get(f);
            // texte déjà traduit morceau par morceau (le code V/L/M/D/O reste, c'est la notation dentaire)
            b.setText(fd.code() + "  " + Traducteur.t(fd.libelle())
                    + (fd.etat() == EtatFace.SAINE ? "" : " · " + Traducteur.t(fd.etat().libelle())));
            b.setIcon(CarreCouleur.plein(faces ? CouleursDentaires.face(fd.etat()) : Charte.SURFACE_ALTERNEE));
            b.setEnabled(faces);
        }
        etatFace.setEnabled(faces);
        remarqueFace.setEnabled(faces);
        enregistrerFace.setEnabled(faces);
        if (!faces) {
            titreFace.setText("Dent absente : changez d'abord son état.");
            infoFace.setText(" ");
        } else if (faceChoisie != null) {
            choisirFace(faceChoisie, false);
        }
    }

    /** Sélectionne une face (clic en 3D ou sur un bouton) et charge son état dans le formulaire. */
    private void choisirFace(Face f, boolean depuis3D) {
        faceChoisie = f;
        if (!dent.etat().aDesFaces()) {
            return;
        }
        boutonsFaces.get(f).setSelected(true);
        FaceDto fd = dent.face(f);
        titreFace.setText("Face " + fd.libelle().toLowerCase() + " (" + fd.code() + ")");
        etatFace.setSelectedItem(fd.etat());
        remarqueFace.setText(fd.remarque() == null ? "" : fd.remarque());
        infoFace.setText(fd.constateLe() == null ? "Jamais notée : saine par défaut."
                : "Constatée le " + horodatage(fd.constateLe()) + " par " + fd.medecin());
        if (vue != null && !depuis3D) {
            vue.selectionner(f);
        }
    }

    private void montrer(Face f) {
        if (vue != null) {
            vue.montrer(f);
        }
        if (f != null && dent.etat().aDesFaces()) {
            choisirFace(f, false);
        }
    }

    private void afficherSurvol(Face f) {
        if (f == null || !dent.etat().aDesFaces()) {
            survol.setText(" ");
            return;
        }
        FaceDto fd = dent.face(f);
        survol.setText(Traducteur.t(fd.libelle()) + " : " + Traducteur.t(fd.etat().libelle()));
    }

    private static Face premiereFaceANoter(DentDto d) {
        return d.faces().stream().filter(f -> f.etat() != EtatFace.SAINE).map(FaceDto::face).findFirst()
                .orElse(Face.OCCLUSALE);
    }

    private static String horodatage(LocalDateTime t) {
        return t.format(HORODATAGE);
    }

    // ----- Actions

    private void enregistrerEtatDent() {
        EtatDent etat = (EtatDent) etatDent.getSelectedItem();
        String remarque = remarqueDent.getText();
        Ui.executer(enregistrerDent, message,
                () -> controller.changerEtatDent(idPatient, numero.numero(), etat, remarque), d -> {
                    mettreAJour(d);
                    Ui.afficherSucces(message, "État de la dent " + d.numero() + " enregistré : " + d.etat().libelle()
                            + (d.etat().aDesFaces() ? "." : " (constats des faces effacés)."));
                });
    }

    private void enregistrerEtatFace() {
        if (faceChoisie == null) {
            message.setForeground(Charte.ROUGE);
            message.setText("Choisissez une face : cliquez dessus en 3D ou sur un bouton.");
            return;
        }
        Face f = faceChoisie;
        EtatFace etat = (EtatFace) etatFace.getSelectedItem();
        String remarque = remarqueFace.getText();
        Ui.executer(enregistrerFace, message,
                () -> controller.changerEtatFace(idPatient, numero.numero(), f, etat, remarque), d -> {
                    mettreAJour(d);
                    Ui.afficherSucces(message, "Face " + d.face(f).libelle().toLowerCase() + " de la "
                            + d.numero() + " : " + d.face(f).etat().libelle() + ".");
                });
    }

    private void mettreAJour(DentDto d) {
        dent = d;
        afficherDent();
        if (vue != null) {
            vue.afficher(d, faceChoisie);
        }
        apresModification.accept(d);
    }

    private void chargerHistorique() {
        Ui.executer(null, message, () -> controller.historique(idPatient, numero.numero()), liste -> {
            actes.remplacer(liste);
            totalActes.setText(liste.isEmpty() ? "Aucun acte enregistré sur cette dent."
                    : liste.size() + " acte(s), du plus récent au plus ancien.");
        });
    }
}
