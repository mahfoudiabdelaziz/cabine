package ma.emsi.cabinet.view.stock;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;

import ma.emsi.cabinet.controller.stock.StockController;
import ma.emsi.cabinet.dto.response.stock.InventaireDto;
import ma.emsi.cabinet.dto.response.stock.LotDto;
import ma.emsi.cabinet.dto.response.stock.ProduitDetailDto;
import ma.emsi.cabinet.dto.response.stock.ProduitStockDto;
import ma.emsi.cabinet.model.entity.stock.CategorieProduit;
import ma.emsi.cabinet.model.entity.stock.EtatStock;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.stock.StockTableModels;
import ma.emsi.cabinet.view.model.stock.StockTableModels.Tableau;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.ChampUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Écran « Stock » (Abdelaziz) : compteurs d'alertes, inventaire filtrable, et pour le produit choisi
 * ses lots, ses derniers mouvements et les actions (entrée, sortie, retrait des périmés). Médecin et secrétaire.
 */
public class StockPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String TOUTES = "Toutes les catégories";

    private final transient StockController controller;
    private final Tableau<ProduitStockDto> produits = StockTableModels.produits();
    private final Tableau<LotDto> lots = StockTableModels.lots();
    private final Tableau<ma.emsi.cabinet.dto.response.stock.MouvementDto> mouvements = StockTableModels.mouvements();
    private final JTable table = new JTable(produits);
    private final JTextField recherche = new JTextField();
    private final JComboBox<Object> categorie = new JComboBox<>();
    private final JCheckBox alertes = new JCheckBox("Alertes seulement");
    private final JButton actualiser = Ui.boutonSecondaire("Actualiser");
    private final JLabel[] compteurs = new JLabel[5];
    private final JLabel titreDetail = new JLabel("Choisissez un produit");
    private final JLabel infoDetail = new JLabel(" ");
    private final JButton entree = Ui.bouton("Entrée");
    private final JButton sortie = Ui.boutonSecondaire("Sortie");
    private final JButton perimes = Ui.boutonSecondaire("Retirer les périmés");
    private final JButton modifier = Ui.boutonSecondaire("Modifier");
    private final JButton retirer = Ui.boutonSecondaire("Retirer de la liste");
    private final JLabel message = Ui.message();
    private transient ProduitStockDto choisi;

    public StockPanel(StockController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setBackground(Charte.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        add(haut(), BorderLayout.NORTH);
        JPanel centre = new JPanel(new BorderLayout(16, 0));
        centre.setOpaque(false);
        centre.add(tableau(), BorderLayout.CENTER);
        centre.add(detail(), BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        afficherDetail(null);
    }

    private JPanel haut() {
        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = new JLabel("Stock des produits", Theme.symbol(Symbol.PACKAGE, 26, Charte.PRIMAIRE), JLabel.LEFT);
        titre.setFont(Charte.gras(24));
        titre.setIconTextGap(10);
        JLabel sousTitre = new JLabel("Médicaments et consommables du cabinet  •  suivi par lot et par date de péremption");
        sousTitre.setForeground(Charte.TEXTE_DOUX);
        titres.add(titre);
        titres.add(sousTitre);
        JButton nouveau = Ui.bouton("Nouveau produit");
        nouveau.setIcon(Theme.symbol(Symbol.ADD, 17, Charte.TEXTE_INVERSE));
        nouveau.addActionListener(e -> new ProduitDialog(fenetre(), controller, null,
                p -> recharger("Produit « " + p.nom() + " » ajouté : faites une entrée pour le mettre en stock."))
                .setVisible(true));
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(nouveau);
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);
        ligne.add(titres, BorderLayout.WEST);
        ligne.add(droite, BorderLayout.EAST);
        haut.add(ligne, BorderLayout.NORTH);

        JPanel bas = new JPanel(new BorderLayout(0, 12));
        bas.setOpaque(false);
        JPanel cartes = new JPanel(new GridLayout(1, 5, 12, 0));
        cartes.setOpaque(false);
        String[] libelles = {"Produits suivis", "Ruptures", "À commander", "Péremption < 30 jours", "Lots périmés"};
        Color[] couleurs = {Charte.PRIMAIRE, Charte.ROUGE, Charte.ORANGE, Charte.VIOLET, Charte.ROUGE};
        for (int i = 0; i < 5; i++) {
            PanneauCarte carte = new PanneauCarte(new BorderLayout(0, 2), 12);
            compteurs[i] = new JLabel("–");
            compteurs[i].setFont(Charte.gras(24));
            compteurs[i].setForeground(couleurs[i]);
            JLabel l = new JLabel(libelles[i]);
            l.setFont(Charte.police(Font.PLAIN, 12));
            l.setForeground(Charte.TEXTE_DOUX);
            carte.add(compteurs[i], BorderLayout.CENTER);
            carte.add(l, BorderLayout.SOUTH);
            cartes.add(carte);
        }
        bas.add(cartes, BorderLayout.NORTH);

        PanneauCarte filtres = new PanneauCarte(new BorderLayout(12, 0), 10);
        recherche.putClientProperty(ChampUI.INDICATION, "Rechercher un produit ou un fournisseur");
        recherche.putClientProperty(ChampUI.ICONE, Theme.symbol(Symbol.SEARCH, 17, Charte.TEXTE_DOUX));
        recherche.addActionListener(e -> recharger());
        filtres.add(recherche, BorderLayout.CENTER);
        JPanel options = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        options.setOpaque(false);
        categorie.addItem(TOUTES);
        for (CategorieProduit c : CategorieProduit.values()) {
            categorie.addItem(c);
        }
        categorie.addActionListener(e -> recharger());
        alertes.setOpaque(false);
        alertes.addActionListener(e -> recharger());
        actualiser.setIcon(Theme.symbol(Symbol.REFRESH, 16, Charte.PRIMAIRE));
        actualiser.addActionListener(e -> recharger());
        options.add(categorie);
        options.add(alertes);
        options.add(actualiser);
        filtres.add(options, BorderLayout.EAST);
        bas.add(filtres, BorderLayout.SOUTH);
        haut.add(bas, BorderLayout.SOUTH);
        return haut;
    }

    private JScrollPane tableau() {
        table.setRowHeight(38);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                chargerDetail();
            }
        });
        int[] largeurs = {210, 110, 150, 50, 100, 175};
        table.getColumnModel().getColumn(5).setMinWidth(150);
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean sel, boolean focus,
                                                           int ligne, int colonne) {
                super.getTableCellRendererComponent(t, valeur, sel, focus, ligne, colonne);
                EtatStock etat = produits.getLigne(t.convertRowIndexToModel(ligne)).etat();
                setForeground(sel ? t.getSelectionForeground() : couleur(etat));
                setFont(getFont().deriveFont(Font.BOLD));
                return this;
            }
        });
        return new JScrollPane(table);
    }

    private JComponent detail() {
        PanneauCarte carte = new PanneauCarte(null, 16);
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setPreferredSize(new Dimension(380, 400));
        titreDetail.setFont(Charte.police(Font.BOLD, 16));
        titreDetail.setForeground(Charte.TEXTE);
        infoDetail.setFont(Charte.police(Font.PLAIN, 12));
        infoDetail.setForeground(Charte.TEXTE_DOUX);
        carte.add(aGauche(titreDetail));
        carte.add(aGauche(infoDetail));
        JPanel actions = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 6));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(4, -6, 4, 0));
        entree.setIcon(Theme.symbol(Symbol.ADD, 16, Charte.TEXTE_INVERSE));
        entree.addActionListener(e -> mouvement(true));
        sortie.addActionListener(e -> mouvement(false));
        perimes.setForeground(Charte.ROUGE);
        perimes.addActionListener(e -> retirerPerimes());
        modifier.addActionListener(e -> new ProduitDialog(fenetre(), controller, choisi,
                p -> recharger("Produit « " + p.nom() + " » modifié.")).setVisible(true));
        retirer.addActionListener(e -> retirerProduit());
        actions.add(entree);
        actions.add(sortie);
        actions.add(perimes);
        actions.add(modifier);
        actions.add(retirer);
        carte.add(aGauche(actions));
        carte.add(aGauche(sousTitre("Lots en stock (péremption la plus proche d'abord)")));
        carte.add(aGauche(petitTableau(lots, new int[] {90, 150, 50}, 120)));
        carte.add(aGauche(sousTitre("Derniers mouvements")));
        carte.add(aGauche(petitTableau(mouvements, new int[] {80, 150, 45, 100}, 170)));
        return carte;
    }

    private static JScrollPane petitTableau(Tableau<?> modele, int[] largeurs, int hauteur) {
        JTable t = new JTable(modele);
        t.setRowHeight(28);
        t.setFillsViewportHeight(true);
        for (int i = 0; i < largeurs.length; i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        JScrollPane s = new JScrollPane(t);
        s.setPreferredSize(new Dimension(340, hauteur));
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
        return s;
    }

    private static JLabel sousTitre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_MOYEN);
        l.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
        return l;
    }

    private static JComponent aGauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    static Color couleur(EtatStock etat) {
        return switch (etat) {
            case RUPTURE, PERIME -> Charte.ROUGE;
            case A_COMMANDER -> Charte.ORANGE;
            case PEREMPTION_PROCHE -> Charte.VIOLET;
            case OK -> Charte.VERT;
        };
    }

    private Window fenetre() {
        return SwingUtilities.getWindowAncestor(this);
    }

    // ----- Données

    /** Appelé par la fenêtre principale à chaque ouverture de l'écran. */
    public void recharger() {
        recharger(null);
    }

    private void recharger(String reussite) {
        String texte = recherche.getText();
        CategorieProduit c = categorie.getSelectedItem() instanceof CategorieProduit x ? x : null;
        boolean seulementAlertes = alertes.isSelected();
        Long avant = choisi == null ? null : choisi.id();
        Ui.executer(actualiser, message, () -> controller.inventaire(texte, c, seulementAlertes), inv -> {
            afficherInventaire(inv);
            int ligne = 0;
            for (int i = 0; i < inv.produits().size(); i++) {
                if (avant != null && inv.produits().get(i).id() == avant) {
                    ligne = i;
                }
            }
            if (!inv.produits().isEmpty()) {
                table.setRowSelectionInterval(ligne, ligne);
            } else {
                afficherDetail(null);
            }
            if (reussite != null) {
                Ui.afficherSucces(message, reussite);
            }
        });
    }

    private void afficherInventaire(InventaireDto inv) {
        produits.remplacer(inv.produits());
        long[] valeurs = {inv.totalProduits(), inv.ruptures(), inv.aCommander(), inv.peremptionsProches(), inv.perimes()};
        for (int i = 0; i < 5; i++) {
            compteurs[i].setText(String.valueOf(valeurs[i]));
        }
    }

    private void chargerDetail() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            afficherDetail(null);
            return;
        }
        ProduitStockDto p = produits.getLigne(table.convertRowIndexToModel(ligne));
        Ui.executer(null, message, () -> controller.detail(p.id()), this::afficherDetail);
    }

    private void afficherDetail(ProduitDetailDto d) {
        choisi = d == null ? null : d.produit();
        boolean ok = d != null;
        entree.setEnabled(ok);
        sortie.setEnabled(ok && d.produit().stockUtilisable() > 0);
        perimes.setEnabled(ok && d.produit().stockPerime() > 0);
        modifier.setEnabled(ok);
        retirer.setEnabled(ok && d.produit().stockUtilisable() + d.produit().stockPerime() == 0);
        if (!ok) {
            titreDetail.setText("Choisissez un produit");
            infoDetail.setText(" ");
            lots.remplacer(java.util.List.of());
            mouvements.remplacer(java.util.List.of());
            return;
        }
        ProduitStockDto p = d.produit();
        titreDetail.setText(p.nom());
        titreDetail.setForeground(Charte.TEXTE);
        infoDetail.setText("<html>" + p.categorie().libelle() + "  •  " + p.stockUtilisable() + " " + p.unite()
                + " utilisable(s), seuil " + p.seuilAlerte()
                + (p.fournisseur() == null ? "" : "  •  " + p.fournisseur())
                + "<br><b style='color:" + hex(couleur(p.etat())) + "'>" + p.etat().libelle() + "</b></html>");
        lots.remplacer(d.lots());
        mouvements.remplacer(d.mouvements());
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    // ----- Actions

    private void mouvement(boolean estEntree) {
        if (choisi == null) {
            return;
        }
        ProduitStockDto p = choisi;
        new MouvementDialog(fenetre(), controller, p, estEntree, d -> recharger((estEntree ? "Entrée" : "Sortie")
                + " enregistrée : " + d.produit().stockUtilisable() + " " + d.produit().unite() + " de « "
                + d.produit().nom() + " » en stock.")).setVisible(true);
    }

    private void retirerPerimes() {
        if (choisi == null) {
            return;
        }
        ProduitStockDto p = choisi;
        int choix = JOptionPane.showConfirmDialog(this, "Retirer du stock " + p.stockPerime() + " " + p.unite()
                + " périmé(s) de « " + p.nom() + " » ?\nChaque lot retiré reste dans l'historique.",
                "Retirer les lots périmés", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) {
            Ui.executer(perimes, message, () -> controller.retirerPerimes(p.id()),
                    d -> recharger("Lots périmés de « " + p.nom() + " » retirés du stock."));
        }
    }

    private void retirerProduit() {
        if (choisi == null) {
            return;
        }
        ProduitStockDto p = choisi;
        int choix = JOptionPane.showConfirmDialog(this, "Retirer « " + p.nom() + " » de la liste des produits ?\n"
                + "Son historique est conservé.", "Retirer le produit", JOptionPane.YES_NO_OPTION);
        if (choix == JOptionPane.YES_OPTION) {
            Ui.executer(retirer, message, () -> {
                controller.desactiver(p.id());
                return p;
            }, x -> {
                choisi = null;
                recharger("« " + p.nom() + " » retiré de la liste.");
            });
        }
    }
}
