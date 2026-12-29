package ma.emsi.cabinet.view;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.controller.DashboardController;
import ma.emsi.cabinet.dto.response.*;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.view.model.*;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.theme.Bandeau;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.Pastille;
import ma.emsi.cabinet.view.theme.Pictos;
import static ma.emsi.cabinet.view.DashboardStyle.*;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;

/** BF-33/BF-34 : présentation du tableau de bord, sans SQL ni règle métier dans la vue. */
public class DashboardPanel extends JPanel {
    private static final DateTimeFormatter JOUR_MOIS = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final transient DashboardController controller;
    private final transient ChargeController chargeController;
    private final boolean medecin;
    private final JSpinner debut = Ui.selecteurDate(LocalDate.now().withDayOfMonth(1)), fin = Ui.selecteurDate(LocalDate.now());
    private final JButton actualiser = new JButton("Actualiser", Theme.symbol(Symbol.REFRESH, 16, Charte.TEXTE_INVERSE));
    private final JLabel message = Ui.message();
    private final JLabel periode = label(" ", 14, false, Charte.alpha(Charte.TEXTE_INVERSE, 225));
    private final JLabel resume = label("Chargement de l’activité…", 22, true, Charte.TEXTE_INVERSE);
    private final JLabel recettes = label("—", 20, true, TEAL), recettesBilan = label("—", 15, true, INK),
            charges = label("—", 15, true, INK), solde = label("—", 18, true, TEAL);
    private final JPanel cartes = clear(new GridLayout(1, 4, 16, 0));
    private final JPanel raccourcis = clear(new ma.emsi.cabinet.view.theme.WrapLayout(FlowLayout.LEFT, 8, 0));
    private final Liste rendezVous = new Liste("Aucun rendez-vous sur la période."),
            fileAttente = new Liste("Personne en salle d’attente."),
            dernieres = new Liste("Aucune charge sur la période.");
    private final JLabel nbRendezVous = new Pastille("0", Charte.BLEU, Charte.BLEU_DOUX),
            nbAttente = new Pastille("0", Charte.ORANGE, Charte.ORANGE_DOUX);
    private final RevenueChart courbe = new RevenueChart();
    private final FinanceRing anneau = new FinanceRing();
    private boolean pending;

    public DashboardPanel(DashboardController controller, UtilisateurDetailsDto utilisateur) { this(controller, utilisateur, null); }

    public DashboardPanel(DashboardController controller, UtilisateurDetailsDto utilisateur, ChargeController chargeController) {
        this.controller = controller;
        this.medecin = utilisateur.role() == Role.MEDECIN;
        this.chargeController = medecin ? chargeController : null;
        setLayout(new BorderLayout());
        setBackground(BG);

        JPanel contenu = new JPanel(new GridBagLayout()) {
            @Override public Dimension getPreferredSize() {           // suit la largeur visible, défile en hauteur
                Dimension d = super.getPreferredSize();
                Container vue = getParent();
                return vue == null ? d : new Dimension(Math.max(vue.getWidth(), 760), d.height);
            }
        };
        contenu.setBackground(BG);
        contenu.setBorder(BorderFactory.createEmptyBorder(22, 26, 26, 26));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.anchor = GridBagConstraints.NORTH;
        g.insets = new Insets(0, 0, 18, 0);
        g.insets = new Insets(0, 0, 8, 0);
        contenu.add(souple(enTete()), g);
        g.insets = new Insets(0, 0, 18, 0);
        contenu.add(souple(bandeau()), g);
        metrics(null);
        contenu.add(souple(cartes), g);
        contenu.add(souple(ligneFinances()), g);
        g.insets = new Insets(0, 0, 0, 0);
        contenu.add(souple(ligneListes()), g);
        g.weighty = 1; g.fill = GridBagConstraints.BOTH;
        contenu.add(clear(new BorderLayout()), g);

        JScrollPane scroll = new JScrollPane(contenu);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll);
        actualiser.addActionListener(e -> recharger());
    }

    /**
     * Ligne dont la largeur demandée ne compte pas : GridBagLayout ne bascule ainsi jamais sur les tailles
     * minimales (qui écrasaient le graphique sur un petit écran). La hauteur reste celle du contenu.
     */
    private static JPanel souple(JComponent ligne) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(10, super.getPreferredSize().height); }
            @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        };
        p.setOpaque(false);
        p.add(ligne);
        return p;
    }

    /** Raccourci affiché dans le bandeau (MainFrame y met les écrans auxquels l'utilisateur a droit). */
    public void ajouterRaccourci(String libelle, Symbol symbole, Runnable action) {
        JButton b = new JButton(libelle, Theme.symbol(symbole, 16, Charte.PRIMAIRE));
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
        b.setForeground(Charte.TEXTE);
        b.addActionListener(e -> action.run());
        raccourcis.add(b);
        raccourcis.revalidate();
    }

    private JPanel enTete() {
        JPanel haut = clear(new BorderLayout(12, 4));
        JPanel titres = clear(new GridLayout(2, 1, 0, 2));
        titres.add(label("Tableau de bord", 24, true, INK));
        titres.add(label("Vue d’ensemble de l’activité du cabinet", 13, false, MUTED));
        haut.add(titres, BorderLayout.WEST);
        JPanel filtres = clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filtres.add(label("Du", 13, true, MUTED)); filtres.add(debut);
        filtres.add(label("Au", 13, true, MUTED)); filtres.add(fin);
        button(actualiser); filtres.add(actualiser);
        JPanel droite = clear(new GridBagLayout());
        droite.add(filtres);
        haut.add(droite, BorderLayout.EAST);
        haut.add(message, BorderLayout.SOUTH);
        return haut;
    }

    private JPanel bandeau() {
        Bandeau b = new Bandeau(new BorderLayout(0, 16));
        JPanel textes = clear(new GridLayout(3, 1, 0, 4));
        textes.add(label("ACTIVITÉ DE LA PÉRIODE", 11, true, Charte.alpha(Charte.TEXTE_INVERSE, 200)));
        textes.add(resume);
        textes.add(periode);
        b.add(textes, BorderLayout.CENTER);
        raccourcis.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));   // aligne le 1er bouton sur le texte
        b.add(raccourcis, BorderLayout.SOUTH);
        return b;
    }

    private JPanel ligneFinances() {
        JPanel ligne = clear(new BorderLayout(16, 0));

        JPanel graph = card(new BorderLayout(0, 10));
        JPanel graphHead = clear(new BorderLayout());
        JPanel titre = clear(new GridLayout(2, 1, 0, 2));
        titre.add(label("Évolution des recettes", 16, true, INK));
        titre.add(label("Montants encaissés par sous-période (MAD)", 12, false, MUTED));
        graphHead.add(titre, BorderLayout.WEST);
        graphHead.add(recettes, BorderLayout.EAST);
        graph.add(graphHead, BorderLayout.NORTH);
        graph.add(courbe);
        ligne.add(graph, BorderLayout.CENTER);

        if (medecin) {                            // anneau au-dessus des chiffres : tient dans une colonne étroite
            JPanel bilan = card(new BorderLayout(0, 12));
            bilan.setPreferredSize(new Dimension(330, 0));
            bilan.add(label("Bilan financier", 16, true, INK), BorderLayout.NORTH);
            anneau.setPreferredSize(new Dimension(120, 120));
            bilan.add(anneau, BorderLayout.CENTER);
            JPanel chiffres = clear(new GridLayout(3, 1, 0, 8));
            chiffres.add(pair("Recettes", recettesBilan, TEAL));
            chiffres.add(pair("Charges", charges, PINK));
            chiffres.add(pair("Solde global", solde, INK));
            bilan.add(chiffres, BorderLayout.SOUTH);
            ligne.add(bilan, BorderLayout.EAST);
        }
        return ligne;
    }

    private JPanel ligneListes() {
        JPanel listes = clear(new GridLayout(1, medecin && chargeController != null ? 3 : 2, 16, 0));
        listes.add(carteListe("Rendez-vous", "Sur la période choisie", nbRendezVous, rendezVous));
        listes.add(carteListe("File d’attente", "Patients arrivés, pas encore reçus", nbAttente, fileAttente));
        if (medecin && chargeController != null) {
            listes.add(carteListe("Dernières charges", "Les 5 plus récentes", null, dernieres));
        }
        return listes;
    }

    private static JPanel pair(String name, JLabel value, Color puce) {
        JPanel p = clear(new BorderLayout(8, 0));
        JLabel nom = label(name, 13, false, MUTED);
        nom.setIcon(point(puce));
        nom.setIconTextGap(8);
        p.add(nom, BorderLayout.WEST);
        p.add(value, BorderLayout.EAST);
        return p;
    }

    private static Icon point(Color c) {
        return new Icon() {
            public int getIconWidth() { return 10; }
            public int getIconHeight() { return 10; }
            public void paintIcon(Component comp, Graphics gr, int x, int y) {
                Graphics2D a = (Graphics2D) gr.create(); smooth(a); a.setColor(c); a.fillOval(x, y, 10, 10); a.dispose();
            }
        };
    }

    private static JPanel carteListe(String titre, String sousTitre, JLabel compteur, Liste liste) {
        JPanel p = card(new BorderLayout(0, 12));
        JPanel head = clear(new BorderLayout(8, 0));
        JPanel textes = clear(new GridLayout(2, 1, 0, 2));
        textes.add(label(titre, 16, true, INK));
        textes.add(label(sousTitre, 12, false, MUTED));
        head.add(textes, BorderLayout.WEST);
        if (compteur != null) {
            JPanel c = clear(new GridBagLayout()); c.add(compteur); head.add(c, BorderLayout.EAST);
        }
        p.add(head, BorderLayout.NORTH);
        JScrollPane s = new JScrollPane(liste);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.setPreferredSize(new Dimension(160, 268));
        p.add(s);
        return p;
    }

    private void metrics(DashboardDto x) {
        cartes.removeAll();
        cartes.add(metric("Patients actifs", x == null ? "—" : "" + x.patientsActifs(), "Total du cabinet",
                Theme.symbol(Symbol.SEX, 24, Charte.PRIMAIRE), Charte.PRIMAIRE_DOUX));
        cartes.add(metric("Rendez-vous", x == null ? "—" : "" + x.rendezVous(), "Sur la période",
                Theme.symbol(Symbol.APPOINTMENT, 24, Charte.BLEU), Charte.BLEU_DOUX));
        cartes.add(metric("Patients reçus", x == null ? "—" : "" + x.patientsRecus(), "Sur la période",
                Theme.symbol(Symbol.USER_CHECK, 24, Charte.VIOLET), Charte.VIOLET_DOUX));
        cartes.add(metric("Consultations", x == null ? "—" : "" + x.consultations(), "Sur la période",
                Theme.symbol(Symbol.CONSULTATION, 24, Charte.ORANGE), Charte.ORANGE_DOUX));
        ((JComponent) cartes.getComponent(0)).setToolTipText("Total global des patients actifs, indépendamment de la période.");
        cartes.revalidate();
        cartes.repaint();
    }

    private record Lecture(DashboardDto dto, List<BigDecimal> valeurs, List<String> dates, List<ChargeDto> depenses) {}

    public void recharger() {
        if (!actualiser.isEnabled()) { pending = true; return; }
        try { debut.commitEdit(); fin.commitEdit(); }
        catch (java.text.ParseException e) { Ui.afficherErreur(message, new ma.emsi.cabinet.exception.ValidationException("Date invalide.")); return; }
        LocalDate d = Ui.lireDate(debut), f = Ui.lireDate(fin);
        actualiser.setEnabled(false); message.setText("Chargement…"); message.setForeground(MUTED);
        new SwingWorker<Lecture, Void>() {
            protected Lecture doInBackground() {
                DashboardDto x = controller.charger(d, f);
                List<BigDecimal> v = new ArrayList<>(); List<String> l = new ArrayList<>();
                long n = ChronoUnit.DAYS.between(d, f) + 1; int segments = (int) Math.min(4, n);
                for (int i = 0; i < segments; i++) {
                    LocalDate a = d.plusDays(n * i / segments), b = d.plusDays(n * (i + 1) / segments - 1);
                    v.add(segments == 1 ? x.recettes() : controller.charger(a, b).recettes());
                    l.add(a.format(JOUR_MOIS));
                }
                List<ChargeDto> c = x.chargesVisibles() && chargeController != null ? chargeController.lister(d, f).stream().limit(5).toList() : List.of();
                return new Lecture(x, v, l, c);
            }
            protected void done() {
                actualiser.setEnabled(true);
                try { afficher(get(), d, f); message.setText(" "); }
                catch (java.util.concurrent.ExecutionException e) { Ui.afficherErreur(message, e.getCause()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                finally { if (pending) { pending = false; recharger(); } }
            }
        }.execute();
    }

    private void afficher(Lecture lecture, LocalDate d, LocalDate f) {
        DashboardDto x = lecture.dto();
        metrics(x);
        resume.setText(x.rendezVous() + " rendez-vous · " + x.patientsRecus() + " patient(s) reçu(s) · " + Formats.montant(x.recettes()));
        periode.setText("Du " + Formats.date(d) + " au " + Formats.date(f));
        recettes.setText(Formats.montant(x.recettes()));
        recettesBilan.setText(Formats.montant(x.recettes()));
        courbe.setData(lecture.valeurs(), lecture.dates());
        if (x.chargesVisibles()) {
            charges.setText(Formats.montant(x.charges()));
            solde.setText(Formats.montant(x.solde()));
            solde.setForeground(x.solde().signum() < 0 ? PINK : TEAL);
            anneau.setData(x.recettes(), x.charges());
        } else {
            charges.setText("—"); solde.setText("—"); anneau.setData(BigDecimal.ZERO, BigDecimal.ZERO);
        }
        rendezVous.remplacer(x.listeRendezVous().stream().map(DashboardPanel::ligneRendezVous).toList());
        fileAttente.remplacer(x.fileAttente().stream().map(DashboardPanel::ligneRendezVous).toList());
        dernieres.remplacer(lecture.depenses().stream().map(DashboardPanel::ligneCharge).toList());
        nbRendezVous.setText(String.valueOf(x.listeRendezVous().size()));
        nbAttente.setText(String.valueOf(x.fileAttente().size()));
    }

    private static JPanel ligneRendezVous(RendezVousLigneDto r) {
        String quand = r.heure() == null ? "" : r.heure().format(JOUR_MOIS) + " · " + r.heure().format(HEURE);
        return ligne(Pictos.avatar(r.patient(), 36), r.patient(), quand, Pastille.statut(r.statut()));
    }

    private static JPanel ligneCharge(ChargeDto c) {
        JLabel montant = label("− " + Formats.montant(c.montant()), 13, true, PINK);
        return ligne(Pictos.badge(Theme.symbol(Symbol.FINANCE, 18, Charte.ROUGE), Charte.ROUGE_DOUX, 36),
                c.titre(), Formats.date(c.date()), montant);
    }

    private static JPanel ligne(Icon icone, String titre, String detail, JComponent droite) {
        JPanel l = clear(new BorderLayout(12, 0));
        l.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
        l.add(new JLabel(icone), BorderLayout.WEST);
        JPanel textes = clear(new GridLayout(2, 1, 0, 1));
        textes.add(label(titre, 13, true, INK));
        textes.add(label(detail, 12, false, MUTED));
        l.add(textes, BorderLayout.CENTER);
        JPanel d = clear(new GridBagLayout()); d.add(droite);
        l.add(d, BorderLayout.EAST);
        return l;
    }

    /** Liste verticale de lignes séparées par un trait fin, avec un message quand elle est vide. */
    private static final class Liste extends JPanel implements Scrollable {
        private final String vide;
        Liste(String vide) {
            this.vide = vide;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            remplacer(List.of());
        }
        void remplacer(List<JPanel> lignes) {
            removeAll();
            if (lignes.isEmpty()) {
                JLabel l = label(vide, 13, false, MUTED);
                l.setBorder(BorderFactory.createEmptyBorder(24, 4, 24, 4));
                l.setAlignmentX(LEFT_ALIGNMENT);
                add(l);
            }
            for (int i = 0; i < lignes.size(); i++) {
                JPanel l = lignes.get(i);
                if (i > 0) l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), l.getBorder()));
                l.setAlignmentX(LEFT_ALIGNMENT);
                l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
                add(l);
            }
            revalidate();
            repaint();
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int dir) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int dir) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
