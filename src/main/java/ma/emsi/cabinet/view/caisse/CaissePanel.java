package ma.emsi.cabinet.view.caisse;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

import ma.emsi.cabinet.controller.caisse.CaisseController;
import ma.emsi.cabinet.dto.response.caisse.JournalCaisseDto;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.facturation.Montants;
import ma.emsi.cabinet.view.model.caisse.CaisseTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Bandeau;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;

/**
 * Écran « Caisse » : total encaissé dans la journée, détail par mode de paiement et liste des encaissements.
 * Chaque paiement enregistré dans Facturation y apparaît tout de suite. Le médecin voit aussi les dépenses et le solde.
 */
public class CaissePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient CaisseController controller;
    private final JSpinner date = Ui.selecteurDate(LocalDate.now());
    private final JButton actualiser = Ui.boutonSecondaire("Actualiser");
    private final JLabel message = Ui.message();
    private final JLabel total = new JLabel(Montants.formater(null));
    private final JLabel detailTotal = new JLabel(" ");
    private final JLabel mois = new JLabel(Montants.formater(null));
    private final JLabel depenses = new JLabel(Montants.formater(null));
    private final JLabel solde = new JLabel(Montants.formater(null));
    private final JPanel blocSolde = new JPanel(new GridLayout(1, 2, 34, 0));
    private final Map<ModePaiement, JLabel> parMode = new EnumMap<>(ModePaiement.class);
    private final CaisseTableModel modele = new CaisseTableModel();
    private final JTable table = new JTable(modele);

    public CaissePanel(CaisseController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 16));
        setBackground(Ui.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        JPanel haut = new JPanel(new BorderLayout(0, 16));
        haut.setOpaque(false);
        haut.add(entete(), BorderLayout.NORTH);
        haut.add(bandeau(), BorderLayout.CENTER);
        haut.add(cartes(), BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);
        add(liste(), BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        actualiser.addActionListener(e -> recharger());
        date.addChangeListener(e -> recharger());
    }

    /** Appelé par MainFrame à chaque ouverture de l'écran. */
    public void recharger() {
        LocalDate jour = Ui.lireDate(date);
        Ui.executer(actualiser, message, () -> controller.journal(jour), this::afficher);
    }

    /** Revient à la caisse d'aujourd'hui (après un encaissement). */
    public void aujourdhui() {
        date.setValue(java.util.Date.from(LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));
        recharger();
    }

    private void afficher(JournalCaisseDto j) {
        total.setText(Montants.formater(j.total()));
        int n = j.lignes().size();
        detailTotal.setText(n == 0 ? "Aucun encaissement ce jour" : n + " encaissement(s)");
        mois.setText(Montants.formater(j.totalMois()));
        j.parMode().forEach((mode, montant) -> parMode.get(mode).setText(Montants.formater(montant)));
        blocSolde.setVisible(j.depenses() != null);
        if (j.depenses() != null) {
            depenses.setText(Montants.formater(j.depenses()));
            solde.setText(Montants.formater(j.solde()));
        }
        modele.remplacer(j.lignes());
    }

    private JPanel entete() {
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = Ui.titre("Caisse");
        titre.setIcon(Theme.symbol(Symbol.CASH, 26, Charte.PRIMAIRE));
        titre.setIconTextGap(10);
        titres.add(titre);
        JLabel sousTitre = new JLabel("Encaissements de la journée, mis à jour à chaque paiement");
        sousTitre.setForeground(Charte.TEXTE_DOUX);
        titres.add(sousTitre);
        JPanel commandes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        commandes.setOpaque(false);
        JLabel jour = new JLabel("Jour");
        jour.setForeground(Charte.TEXTE_DOUX);
        commandes.add(jour);
        commandes.add(date);
        actualiser.setIcon(Theme.symbol(Symbol.REFRESH, 16, Charte.PRIMAIRE));
        commandes.add(actualiser);
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(commandes);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(titres, BorderLayout.CENTER);
        p.add(droite, BorderLayout.EAST);
        return p;
    }

    private JPanel bandeau() {
        Bandeau b = new Bandeau(new BorderLayout(24, 0));
        JPanel gauche = new JPanel(new GridLayout(3, 1, 0, 3));
        gauche.setOpaque(false);
        gauche.add(clair("TOTAL ENCAISSÉ", Font.BOLD, 11));
        total.setFont(Charte.gras(32));
        total.setForeground(Charte.TEXTE_INVERSE);
        gauche.add(total);
        detailTotal.setFont(Charte.police(Font.PLAIN, 13));
        detailTotal.setForeground(Charte.TEXTE_INVERSE);
        gauche.add(detailTotal);
        b.add(gauche, BorderLayout.CENTER);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 34, 0));
        droite.setOpaque(false);
        blocSolde.setOpaque(false);
        blocSolde.setVisible(false);
        blocSolde.add(chiffre("Dépenses du jour", depenses));
        blocSolde.add(chiffre("Solde du jour", solde));
        droite.add(blocSolde);
        droite.add(chiffre("Encaissé ce mois", mois));
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(droite);
        b.add(centre, BorderLayout.EAST);
        return b;
    }

    private static JPanel chiffre(String libelle, JLabel valeur) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 2));
        p.setOpaque(false);
        p.add(clair(libelle, Font.PLAIN, 13));
        valeur.setFont(Charte.gras(18));
        valeur.setForeground(Charte.TEXTE_INVERSE);
        p.add(valeur);
        return p;
    }

    private static JLabel clair(String texte, int style, float taille) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(style, taille));
        l.setForeground(Charte.TEXTE_INVERSE);
        return l;
    }

    private JPanel cartes() {
        JPanel p = new JPanel(new GridLayout(1, 4, 14, 0));
        p.setOpaque(false);
        ajouterCarte(p, ModePaiement.ESPECES, Symbol.CASH, Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX);
        ajouterCarte(p, ModePaiement.CARTE, Symbol.ID_CARD, Charte.BLEU, Charte.BLEU_DOUX);
        ajouterCarte(p, ModePaiement.CHEQUE, Symbol.INVOICE, Charte.VIOLET, Charte.VIOLET_DOUX);
        ajouterCarte(p, ModePaiement.VIREMENT, Symbol.FINANCE, Charte.ORANGE, Charte.ORANGE_DOUX);
        return p;
    }

    private void ajouterCarte(JPanel p, ModePaiement mode, Symbol symbole, Color couleur, Color fond) {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(12, 0), 14);
        Icon icone = ma.emsi.cabinet.view.theme.Pictos.badge(Theme.symbol(symbole, 20, couleur), fond, 42);
        carte.add(new JLabel(icone), BorderLayout.WEST);
        JPanel textes = new JPanel(new GridLayout(2, 1, 0, 1));
        textes.setOpaque(false);
        JLabel libelle = new JLabel(mode.getLibelle());
        libelle.setForeground(Charte.TEXTE_DOUX);
        libelle.setFont(Charte.police(Font.PLAIN, 13));
        JLabel valeur = new JLabel(Montants.formater(null));
        valeur.setFont(Charte.gras(18));
        parMode.put(mode, valeur);
        textes.add(libelle);
        textes.add(valeur);
        carte.add(textes, BorderLayout.CENTER);
        p.add(carte);
    }

    private JPanel liste() {
        PanneauCarte carte = new PanneauCarte(new BorderLayout(0, 12), 16);
        JLabel titre = new JLabel("Encaissements");
        titre.setFont(Charte.gras(16));
        carte.add(titre, BorderLayout.NORTH);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] largeurs = {70, 230, 190, 150, 130};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        DefaultTableCellRenderer droite = new DefaultTableCellRenderer();
        droite.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(droite);
        carte.add(new JScrollPane(table), BorderLayout.CENTER);
        return carte;
    }
}
