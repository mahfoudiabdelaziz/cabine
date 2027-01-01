package ma.emsi.cabinet.view.cabinet;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import ma.emsi.cabinet.controller.cabinet.CabinetController;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.service.impl.cabinet.CabinetServiceImpl;
import ma.emsi.cabinet.view.DashboardStyle;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.view.theme.Pictos;

/**
 * Écran « Cabinet » (ADMIN) : création du cabinet la première fois, puis configuration.
 * L'identité est imprimée sur les factures, ordonnances et certificats ; les horaires s'appliquent à l'agenda.
 */
public class CabinetPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<DayOfWeek, String> JOURS = new EnumMap<>(Map.of(
            DayOfWeek.MONDAY, "Lundi", DayOfWeek.TUESDAY, "Mardi", DayOfWeek.WEDNESDAY, "Mercredi",
            DayOfWeek.THURSDAY, "Jeudi", DayOfWeek.FRIDAY, "Vendredi", DayOfWeek.SATURDAY, "Samedi",
            DayOfWeek.SUNDAY, "Dimanche"));

    private final transient CabinetController controller;
    private final transient Consumer<CabinetDto> apresEnregistrement;
    private final JTextField nom = champ("Ex. Cabinet dentaire Al Amal");
    private final JTextField adresse = champ("Ex. 12, avenue Mohammed V");
    private final JTextField ville = champ("Ex. Rabat");
    private final JTextField telephone = champ("Ex. 05 37 12 34 56");
    private final JTextField email = champ("Ex. contact@cabinet.ma");
    private final JTextField ice = champ("15 chiffres");
    private final JComboBox<LocalTime> ouverture = heures();
    private final JComboBox<LocalTime> fermeture = heures();
    private final JComboBox<Duree> duree = new JComboBox<>(CabinetServiceImpl.DUREES.stream().map(Duree::new).toArray(Duree[]::new));
    private final Map<DayOfWeek, JCheckBox> jours = new EnumMap<>(DayOfWeek.class);
    private final JButton enregistrer = Ui.bouton("Créer le cabinet");
    private final JLabel message = Ui.message();
    private final JLabel sousTitre = new JLabel(" ");
    private final Pastille etat = new Pastille("…", Charte.TEXTE_MOYEN, Charte.SURVOL);
    private final JLabel apercuNom = new JLabel(" ");
    private final JLabel apercuAdresse = new JLabel(" ");
    private final JLabel apercuContact = new JLabel(" ");
    private final JLabel apercuHoraires = new JLabel(" ");

    /** Choix de la liste « Durée d'un rendez-vous ». */
    private record Duree(int minutes) {
        @Override
        public String toString() {
            return minutes + " min";
        }
    }

    /** @param apresEnregistrement action de la fenêtre principale (nom du cabinet dans le menu) */
    public CabinetPanel(CabinetController controller, Consumer<CabinetDto> apresEnregistrement) {
        this.controller = controller;
        this.apresEnregistrement = apresEnregistrement;
        setLayout(new BorderLayout(0, 18));
        setBackground(Ui.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        add(entete(), BorderLayout.NORTH);

        JPanel colonnes = new PanneauDefilant();
        colonnes.setLayout(new GridBagLayout());
        colonnes.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;
        g.weightx = 0.58;
        g.insets = new Insets(0, 0, 0, 16);
        colonnes.add(carteIdentite(), g);
        g.weightx = 0.42;
        g.insets = new Insets(0, 0, 0, 0);
        JPanel droite = new JPanel(new BorderLayout(0, 16));
        droite.setOpaque(false);
        droite.add(carteHoraires(), BorderLayout.CENTER);
        droite.add(carteApercu(), BorderLayout.SOUTH);
        colonnes.add(droite, g);
        g.gridy = 1;
        g.gridwidth = 2;
        g.insets = new Insets(18, 0, 0, 0);
        colonnes.add(pied(), g);
        g.gridy = 2;
        g.weighty = 1;
        g.insets = new Insets(0, 0, 0, 0);
        colonnes.add(Box.createGlue(), g);                       // petit écran : la page défile
        JScrollPane defilement = new JScrollPane(colonnes);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(18);
        add(defilement, BorderLayout.CENTER);

        ecouter(nom, adresse, ville, telephone, email);
        ouverture.addActionListener(e -> majApercu());
        fermeture.addActionListener(e -> majApercu());
        enregistrer.addActionListener(e -> enregistrer());
        afficher(Optional.empty());
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        Ui.executer(null, message, controller::cabinet, this::afficher);
    }

    private JPanel entete() {
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = Ui.titre("Cabinet");
        titre.setIcon(Theme.symbol(Symbol.HOME, 26, Charte.PRIMAIRE));
        titre.setIconTextGap(10);
        titres.add(titre);
        sousTitre.setForeground(Charte.TEXTE_DOUX);
        titres.add(sousTitre);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(titres, BorderLayout.CENTER);
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(etat);
        p.add(droite, BorderLayout.EAST);
        return p;
    }

    private JPanel carteIdentite() {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(0, 14), 20);
        carte.add(sousTitre("Identité", "Imprimée sur les factures, les ordonnances et les certificats"), BorderLayout.NORTH);
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        GridBagConstraints g = contraintes();
        ligne(formulaire, g, "Nom du cabinet *", nom);
        ligne(formulaire, g, "Adresse *", adresse);
        ligne(formulaire, g, cote(bloc("Ville *", ville), bloc("Téléphone *", telephone)));
        ligne(formulaire, g, cote(bloc("E-mail", email), bloc("ICE", ice)));
        remplir(formulaire, g);
        carte.add(formulaire, BorderLayout.CENTER);
        return carte;
    }

    private JPanel carteHoraires() {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(0, 14), 20);
        carte.add(sousTitre("Horaires et rendez-vous", "Appliqués à l'agenda du secrétariat et des médecins"),
                BorderLayout.NORTH);
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        GridBagConstraints g = contraintes();
        ligne(formulaire, g, cote(bloc("Ouverture *", ouverture), bloc("Fermeture *", fermeture),
                bloc("Durée d'un RDV *", duree)));
        JPanel cases = new JPanel(new GridLayout(0, 4, 6, 6));
        cases.setOpaque(false);
        for (DayOfWeek jour : DayOfWeek.values()) {
            JCheckBox c = new JCheckBox(JOURS.get(jour), jour != DayOfWeek.SUNDAY);
            c.setOpaque(false);
            jours.put(jour, c);
            cases.add(c);
        }
        ligne(formulaire, g, "Jours d'ouverture *", cases);
        remplir(formulaire, g);
        carte.add(formulaire, BorderLayout.CENTER);
        return carte;
    }

    private JPanel carteApercu() {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(14, 8), 16).fond(Charte.PRIMAIRE_DOUX);
        carte.add(new JLabel(Pictos.logo(DashboardStyle.icon("tooth", Charte.TEXTE_INVERSE, 28), 50)), BorderLayout.WEST);
        JPanel textes = new JPanel(new GridLayout(4, 1, 0, 2));
        textes.setOpaque(false);
        apercuNom.setFont(Charte.gras(17));
        apercuNom.setForeground(Charte.PRIMAIRE);
        textes.add(apercuNom);
        for (JLabel l : new JLabel[] {apercuAdresse, apercuContact, apercuHoraires}) {
            l.setFont(Charte.police(Font.PLAIN, 13));
            l.setForeground(Charte.TEXTE_MOYEN);
            textes.add(l);
        }
        carte.add(textes, BorderLayout.CENTER);
        JLabel titre = new JLabel("Aperçu de l'en-tête");
        titre.setFont(Charte.police(Font.BOLD, 12));
        titre.setForeground(Charte.TEXTE_DOUX);
        carte.add(titre, BorderLayout.NORTH);
        return carte;
    }

    private JPanel pied() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boutons.setOpaque(false);
        enregistrer.setIcon(Theme.symbol(Symbol.SAVE, 17, Charte.TEXTE_INVERSE));
        boutons.add(enregistrer);
        boutons.add(Box.createHorizontalStrut(14));
        boutons.add(message);
        p.add(boutons, BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------ données

    private void afficher(Optional<CabinetDto> cabinet) {
        if (cabinet.isEmpty()) {
            sousTitre.setText("Aucun cabinet pour le moment : créez-le, puis ajoutez les comptes de l'équipe.");
            etat.setText("À créer");
            etat.setForeground(Charte.ORANGE);
            etat.setFond(Charte.ORANGE_DOUX);
            enregistrer.setText("Créer le cabinet");
            ouverture.setSelectedItem(LocalTime.of(9, 0));
            fermeture.setSelectedItem(LocalTime.of(18, 0));
            duree.setSelectedItem(new Duree(30));
        } else {
            CabinetDto c = cabinet.get();
            nom.setText(c.nom());
            adresse.setText(c.adresse());
            ville.setText(c.ville());
            telephone.setText(c.telephone());
            email.setText(c.email());
            ice.setText(c.ice());
            ouverture.setSelectedItem(c.ouverture());
            fermeture.setSelectedItem(c.fermeture());
            duree.setSelectedItem(new Duree(c.dureeRdv()));
            jours.forEach((jour, c1) -> c1.setSelected(c.joursOuverts().contains(jour)));
            configure();
        }
        majApercu();
    }

    private void configure() {
        sousTitre.setText("Identité et horaires du cabinet, utilisés par tous les modules");
        etat.setText("Configuré");
        etat.setForeground(Charte.VERT);
        etat.setFond(Charte.VERT_DOUX);
        enregistrer.setText("Enregistrer");
    }

    private void enregistrer() {
        String n = nom.getText();
        String a = adresse.getText();
        String v = ville.getText();
        String t = telephone.getText();
        String e = email.getText();
        String i = ice.getText();
        LocalTime debut = (LocalTime) ouverture.getSelectedItem();
        LocalTime fin = (LocalTime) fermeture.getSelectedItem();
        int d = ((Duree) duree.getSelectedItem()).minutes();
        Set<DayOfWeek> ouverts = EnumSet.noneOf(DayOfWeek.class);
        jours.forEach((jour, c) -> {
            if (c.isSelected()) {
                ouverts.add(jour);
            }
        });
        boolean creation = "Créer le cabinet".equals(enregistrer.getText());
        Ui.executer(enregistrer, message, () -> controller.enregistrer(n, a, v, t, e, i, debut, fin, ouverts, d), c -> {
            afficher(Optional.of(c));
            apresEnregistrement.accept(c);
            Ui.afficherSucces(message, creation
                    ? "Cabinet « " + c.nom() + " » créé. Ajoutez maintenant les comptes dans Utilisateurs."
                    : "Configuration du cabinet enregistrée.");
        });
    }

    private void majApercu() {
        apercuNom.setText(valeur(nom, "Nom du cabinet"));
        apercuAdresse.setText(valeur(adresse, "Adresse") + ", " + valeur(ville, "Ville"));
        String mail = email.getText().strip();
        apercuContact.setText("Tél. " + valeur(telephone, "…") + (mail.isEmpty() ? "" : "  •  " + mail));
        LocalTime debut = (LocalTime) ouverture.getSelectedItem();
        LocalTime fin = (LocalTime) fermeture.getSelectedItem();
        apercuHoraires.setText(debut == null || fin == null ? " "
                : "Ouvert de " + HEURE.format(debut) + " à " + HEURE.format(fin));
    }

    private static String valeur(JTextField champ, String parDefaut) {
        String t = champ.getText().strip();
        return t.isEmpty() ? parDefaut : t;
    }

    // ------------------------------------------------------------------ mise en page

    private void ecouter(JTextField... champs) {
        DocumentListener maj = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                majApercu();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                majApercu();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                majApercu();
            }
        };
        for (JTextField c : champs) {
            c.getDocument().addDocumentListener(maj);
        }
    }

    private static JTextField champ(String indication) {
        JTextField c = new JTextField(20);
        c.putClientProperty(ChampUI.INDICATION, indication);
        return c;
    }

    /** De 06:00 à 23:00, par demi-heure. */
    private static JComboBox<LocalTime> heures() {
        JComboBox<LocalTime> c = new JComboBox<>();
        for (LocalTime h = LocalTime.of(6, 0); !h.isAfter(LocalTime.of(23, 0)) && h.getHour() >= 6; h = h.plusMinutes(30)) {
            c.addItem(h);
        }
        return c;
    }

    private static GridBagConstraints contraintes() {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = new Insets(0, 0, 12, 0);
        return g;
    }

    private static void ligne(JPanel p, GridBagConstraints g, String libelle, Component champ) {
        p.add(bloc(libelle, champ), g);
    }

    private static void ligne(JPanel p, GridBagConstraints g, Component contenu) {
        p.add(contenu, g);
    }

    /** Pousse le formulaire vers le haut de la carte. */
    private static void remplir(JPanel p, GridBagConstraints g) {
        g.weighty = 1;
        g.insets = new Insets(0, 0, 0, 0);
        p.add(Box.createGlue(), g);
    }

    private static JPanel bloc(String libelle, Component champ) {
        JLabel l = new JLabel(libelle);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        l.setLabelFor(champ);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(l, BorderLayout.NORTH);
        p.add(champ, BorderLayout.CENTER);
        return p;
    }

    /** Champs côte à côte, de même largeur. */
    private static JPanel cote(Component... champs) {
        JPanel p = new JPanel(new GridLayout(1, 0, 14, 0));
        p.setOpaque(false);
        for (Component c : champs) {
            p.add(c);
        }
        return p;
    }

    private static JPanel sousTitre(String titre, String detail) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 2));
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(0, 42));
        JLabel t = new JLabel(titre);
        t.setFont(Charte.gras(16));
        JLabel d = new JLabel(detail);
        d.setFont(Charte.police(Font.PLAIN, 12));
        d.setForeground(Charte.TEXTE_DOUX);
        p.add(t);
        p.add(d);
        return p;
    }
}
