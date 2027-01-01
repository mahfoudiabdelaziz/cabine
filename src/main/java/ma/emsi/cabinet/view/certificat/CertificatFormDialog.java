package ma.emsi.cabinet.view.certificat;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import ma.emsi.cabinet.controller.certificat.CertificatController;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.service.impl.certificat.CertificatServiceImpl;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.ChampUI;

/**
 * Rédaction d'un certificat : patient, type, consultation (facultative), période pour un repos ou une dispense,
 * observations. La date et le médecin ne se saisissent pas : c'est aujourd'hui et le médecin connecté.
 */
public class CertificatFormDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String SANS_CONSULTATION = "Aucune (facultatif)";

    private final transient CertificatController controller;
    private final transient Consumer<CertificatDto> apresCreation;
    private final JTextField recherche = new JTextField();
    private final JComboBox<PatientOptionDto> patient = new JComboBox<>();
    private final JComboBox<TypeCertificat> type = new JComboBox<>(TypeCertificat.values());
    private final JComboBox<Object> consultation = new JComboBox<>(new Object[] {SANS_CONSULTATION});
    private final JSpinner debut = Ui.selecteurDate(LocalDate.now());
    private final JSpinner jours = new JSpinner(new SpinnerNumberModel(1, 1, CertificatServiceImpl.JOURS_MAX, 1));
    private final JLabel periode = new JLabel(" ");
    private final JTextArea observations = new JTextArea(4, 30);
    private final JLabel message = Ui.message();
    private final JButton enregistrer = Ui.bouton("Enregistrer et voir l'aperçu");
    private final JPanel lignePeriode = new JPanel(new BorderLayout(0, 6));
    private final Timer delaiRecherche;

    public CertificatFormDialog(Window parent, CertificatController controller, Consumer<CertificatDto> apresCreation) {
        super(parent, "Nouveau certificat", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.apresCreation = apresCreation;
        delaiRecherche = new Timer(300, e -> chercherPatients());
        delaiRecherche.setRepeats(false);

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setBackground(Charte.SURFACE);
        contenu.setBorder(BorderFactory.createEmptyBorder(22, 26, 8, 26));
        contenu.add(entete(), BorderLayout.NORTH);
        contenu.add(formulaire(), BorderLayout.CENTER);

        JButton annuler = Ui.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        enregistrer.addActionListener(e -> enregistrer());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setBackground(Charte.SURFACE);
        boutons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Charte.BORDURE));
        boutons.add(annuler);
        boutons.add(enregistrer);

        setLayout(new BorderLayout());
        add(contenu, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(enregistrer);
        setSize(new Dimension(600, 720));
        setLocationRelativeTo(parent);

        brancher();
        adapterAuType();
        chercherPatients();
    }

    private JComponent entete() {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 2));
        p.setOpaque(false);
        JLabel titre = new JLabel("Nouveau certificat", Theme.symbol(Symbol.CERTIFICATE, 24, Charte.PRIMAIRE),
                JLabel.LEADING);
        titre.setFont(Charte.gras(20));
        titre.setIconTextGap(10);
        JLabel detail = new JLabel("Daté du " + LocalDate.now().format(DATE) + ", à votre nom.");
        detail.setForeground(Charte.TEXTE_DOUX);
        p.add(titre);
        p.add(detail);
        return p;
    }

    private JComponent formulaire() {
        JPanel f = new JPanel(new GridBagLayout());
        f.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        recherche.putClientProperty(ChampUI.INDICATION, "Nom, prénom, CIN ou téléphone");
        recherche.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.SEARCH, 16, Charte.TEXTE_DOUX));
        ajouter(f, g, "Patient *", recherche);
        g.insets = new Insets(0, 0, 14, 0);
        f.add(patient, g);

        type.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur, int index, boolean choisi,
                                                          boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, choisi, focus);
                if (valeur instanceof TypeCertificat t) {
                    setText(t.libelle());
                }
                setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
                return this;
            }
        });
        ajouter(f, g, "Type de certificat *", type);
        ajouter(f, g, "Consultation à l'origine du certificat", consultation);

        JPanel champs = new JPanel(new GridLayout(1, 2, 12, 0));
        champs.setOpaque(false);
        champs.add(colonne("Premier jour *", debut));
        champs.add(colonne("Nombre de jours (1 à " + CertificatServiceImpl.JOURS_MAX + ") *", jours));
        periode.setForeground(Charte.PRIMAIRE);
        periode.setFont(Charte.police(Font.BOLD, 13));
        lignePeriode.setOpaque(false);
        lignePeriode.add(champs, BorderLayout.CENTER);
        lignePeriode.add(periode, BorderLayout.SOUTH);
        g.insets = new Insets(0, 0, 14, 0);
        f.add(lignePeriode, g);

        observations.setLineWrap(true);
        observations.setWrapStyleWord(true);
        observations.setFont(Charte.texte());
        JScrollPane zone = new JScrollPane(observations);
        zone.setPreferredSize(new Dimension(0, 96));
        ajouter(f, g, "Observations (facultatif, imprimées sur le certificat)", zone);
        g.insets = new Insets(0, 0, 0, 0);
        f.add(message, g);
        g.weighty = 1;
        f.add(new JPanel() {
            private static final long serialVersionUID = 1L;
            {
                setOpaque(false);
            }
        }, g);
        return f;
    }

    private static void ajouter(JPanel f, GridBagConstraints g, String libelle, JComponent champ) {
        g.insets = new Insets(0, 0, 6, 0);
        f.add(etiquette(libelle), g);
        g.insets = new Insets(0, 0, 14, 0);
        f.add(champ, g);
    }

    private static JComponent colonne(String libelle, JComponent champ) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(etiquette(libelle), BorderLayout.NORTH);
        p.add(champ, BorderLayout.CENTER);
        return p;
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        return l;
    }

    private void brancher() {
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
        patient.addActionListener(e -> chargerConsultations());
        type.addActionListener(e -> adapterAuType());
        debut.addChangeListener(e -> afficherPeriode());
        jours.addChangeListener(e -> afficherPeriode());
    }

    private void chercherPatients() {
        String texte = recherche.getText();
        Ui.executer(null, message, () -> controller.patients(texte), this::afficherPatients);
    }

    private void afficherPatients(List<PatientOptionDto> trouves) {
        patient.setModel(new DefaultComboBoxModel<>(trouves.toArray(new PatientOptionDto[0])));
        if (trouves.isEmpty()) {
            message.setForeground(Charte.TEXTE_DOUX);
            message.setText("Aucun patient ne correspond à la recherche.");
        }
        chargerConsultations();
    }

    private void chargerConsultations() {
        consultation.setModel(new DefaultComboBoxModel<>(new Object[] {SANS_CONSULTATION}));
        if (patient.getSelectedItem() instanceof PatientOptionDto p) {
            Ui.executer(null, message, () -> controller.consultations(p.id()), liste -> {
                DefaultComboBoxModel<Object> modele = new DefaultComboBoxModel<>();
                modele.addElement(SANS_CONSULTATION);
                liste.forEach(modele::addElement);
                consultation.setModel(modele);
            });
        }
    }

    private void adapterAuType() {
        TypeCertificat t = (TypeCertificat) type.getSelectedItem();
        boolean aDuree = t != null && t.aDuree();
        lignePeriode.setVisible(aDuree);
        afficherPeriode();
        revalidate();
    }

    private void afficherPeriode() {
        LocalDate premier = Ui.lireDate(debut);
        int n = (Integer) jours.getValue();
        periode.setText(premier == null ? " " : "Du " + premier.format(DATE) + " au "
                + premier.plusDays(n - 1L).format(DATE) + " inclus (" + n + (n > 1 ? " jours)" : " jour)"));
    }

    private void enregistrer() {
        if (!(patient.getSelectedItem() instanceof PatientOptionDto p)) {
            message.setForeground(Charte.ROUGE);
            message.setText("Choisissez un patient.");
            return;
        }
        TypeCertificat t = (TypeCertificat) type.getSelectedItem();
        Long idConsultation = consultation.getSelectedItem() instanceof ConsultationOptionDto c ? c.id() : null;
        boolean aDuree = t != null && t.aDuree();
        LocalDate premier = aDuree ? Ui.lireDate(debut) : null;
        Integer n = aDuree ? (Integer) jours.getValue() : null;
        String texte = observations.getText();
        Ui.executer(enregistrer, message,
                () -> controller.creer(p.id(), idConsultation, t, premier, n, texte),
                cree -> {
                    dispose();
                    apresCreation.accept(cree);
                });
    }
}
