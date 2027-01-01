package ma.emsi.cabinet.view.certificat;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;

import ma.emsi.cabinet.controller.certificat.CertificatController;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.certificat.CertificatTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/** Écran « Certificats » (Abdelaziz) : liste filtrée, rédaction, aperçu / impression et annulation. Médecin uniquement. */
public class CertificatPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient CertificatController controller;
    private final CertificatTableModel modele = new CertificatTableModel();
    private final JTable table = new JTable(modele);
    private final JTextField recherche = new JTextField();
    private final JSpinner du = Ui.selecteurDate(LocalDate.now().minusDays(30));
    private final JSpinner au = Ui.selecteurDate(LocalDate.now());
    private final JButton actualiser = Ui.boutonSecondaire("Actualiser");
    private final JButton apercu = Ui.bouton("Aperçu / Imprimer");
    private final JButton annuler = Ui.boutonSecondaire("Annuler le certificat");
    private final JLabel total = new JLabel(" ");
    private final JLabel message = Ui.message();

    public CertificatPanel(CertificatController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 16));
        setBackground(Charte.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        add(haut(), BorderLayout.NORTH);
        add(tableau(), BorderLayout.CENTER);
        add(bas(), BorderLayout.SOUTH);
        mettreAJourBoutons();
    }

    private JPanel haut() {
        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);

        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = new JLabel("Certificats médicaux", Theme.symbol(Symbol.CERTIFICATE, 26, Charte.PRIMAIRE),
                JLabel.LEFT);
        titre.setFont(Charte.gras(24));
        titre.setIconTextGap(10);
        JLabel detail = new JLabel("Rédaction, aperçu et impression des certificats  •  espace médecin");
        detail.setForeground(Charte.TEXTE_DOUX);
        titres.add(titre);
        titres.add(detail);
        JButton nouveau = Ui.bouton("Nouveau certificat");
        nouveau.setIcon(Theme.symbol(Symbol.ADD, 17, Charte.TEXTE_INVERSE));
        nouveau.addActionListener(e -> nouveauCertificat());
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(nouveau);
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);
        ligne.add(titres, BorderLayout.WEST);
        ligne.add(droite, BorderLayout.EAST);
        haut.add(ligne, BorderLayout.NORTH);

        PanneauCarte filtres = new PanneauCarte(new BorderLayout(12, 0), 12);
        recherche.putClientProperty(ChampUI.INDICATION, "Rechercher (numéro, nom ou CIN du patient)");
        recherche.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.SEARCH, 17, Charte.TEXTE_DOUX));
        recherche.addActionListener(e -> recharger());
        filtres.add(recherche, BorderLayout.CENTER);
        JPanel periode = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        periode.setOpaque(false);
        periode.add(etiquette("Du"));
        periode.add(du);
        periode.add(etiquette("Au"));
        periode.add(au);
        actualiser.setIcon(Theme.symbol(Symbol.REFRESH, 16, Charte.PRIMAIRE));
        actualiser.addActionListener(e -> recharger());
        periode.add(actualiser);
        filtres.add(periode, BorderLayout.EAST);
        haut.add(filtres, BorderLayout.SOUTH);
        return haut;
    }

    private JScrollPane tableau() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(40);
        table.getSelectionModel().addListSelectionListener(e -> mettreAJourBoutons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    ouvrirApercu();
                }
            }
        });
        int[] largeurs = {170, 100, 220, 230, 150, 90};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi, boolean focus,
                                                           int ligne, int colonne) {
                super.getTableCellRendererComponent(t, valeur, choisi, focus, ligne, colonne);
                boolean annule = "Annulé".equals(valeur);
                setForeground(annule ? Charte.ROUGE : Charte.VERT);
                setFont(getFont().deriveFont(Font.BOLD));
                CertificatDto c = modele.getLigne(t.convertRowIndexToModel(ligne));
                setToolTipText(annule ? "Motif : " + c.motifAnnulation() : null);
                return this;
            }
        });
        JScrollPane defilement = new JScrollPane(table);
        defilement.setPreferredSize(new Dimension(600, 300));
        return defilement;
    }

    private JPanel bas() {
        JPanel bas = new JPanel(new BorderLayout(12, 4));
        bas.setOpaque(false);
        JPanel actions = new JPanel(new WrapLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, -10, 0, 0));
        apercu.setIcon(Theme.symbol(Symbol.CERTIFICATE, 17, Charte.TEXTE_INVERSE));
        apercu.addActionListener(e -> ouvrirApercu());
        annuler.setForeground(Charte.ROUGE);
        annuler.putClientProperty(BoutonUI.VARIANTE, BoutonUI.SECONDAIRE);
        annuler.addActionListener(e -> annulerSelection());
        actions.add(apercu);
        actions.add(annuler);
        bas.add(actions, BorderLayout.CENTER);
        total.setForeground(Charte.TEXTE_DOUX);
        bas.add(total, BorderLayout.EAST);
        bas.add(message, BorderLayout.SOUTH);
        return bas;
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_DOUX);
        return l;
    }

    /** Appelé par la fenêtre principale à chaque ouverture de l'écran. */
    public void recharger() {
        recharger(null);
    }

    /** Recharge la liste, puis affiche le message de réussite éventuel (sinon il serait effacé par le chargement). */
    private void recharger(String reussite) {
        LocalDate debut = Ui.lireDate(du);
        LocalDate fin = Ui.lireDate(au);
        String texte = recherche.getText();
        Ui.executer(actualiser, message, () -> controller.lister(debut, fin, texte), liste -> {
            modele.remplacer(liste);
            long annules = liste.stream().filter(CertificatDto::annule).count();
            total.setText(liste.size() + " certificat(s)" + (annules > 0 ? " dont " + annules + " annulé(s)" : ""));
            mettreAJourBoutons();
            if (reussite != null) {
                Ui.afficherSucces(message, reussite);
            }
        });
    }

    private CertificatDto selection() {
        int ligne = table.getSelectedRow();
        return ligne < 0 ? null : modele.getLigne(table.convertRowIndexToModel(ligne));
    }

    private void mettreAJourBoutons() {
        CertificatDto c = selection();
        apercu.setEnabled(c != null);
        annuler.setEnabled(c != null && !c.annule());
    }

    private void nouveauCertificat() {
        new CertificatFormDialog(SwingUtilities.getWindowAncestor(this), controller, cree -> {
            recharger("Certificat " + cree.numero() + " enregistré.");
            new CertificatApercuDialog(SwingUtilities.getWindowAncestor(this), cree, controller.entete())
                    .setVisible(true);
        }).setVisible(true);
    }

    private void ouvrirApercu() {
        CertificatDto c = selection();
        if (c != null) {
            new CertificatApercuDialog(SwingUtilities.getWindowAncestor(this), c, controller.entete()).setVisible(true);
        }
    }

    private void annulerSelection() {
        CertificatDto c = selection();
        if (c == null || c.annule()) {
            return;
        }
        Object motif = JOptionPane.showInputDialog(this,
                "Annuler le certificat " + c.numero() + " de " + c.nomPatient() + " ?\n"
                        + "Il restera dans la liste, marqué annulé. Motif de l'annulation :",
                "Annuler le certificat", JOptionPane.WARNING_MESSAGE, null, null, "");
        if (motif == null) {
            return;                                          // l'utilisateur a renoncé
        }
        Ui.executer(annuler, message, () -> controller.annuler(c.id(), motif.toString()), annule -> {
            recharger("Certificat " + annule.numero() + " annulé.");
        });
    }
}
