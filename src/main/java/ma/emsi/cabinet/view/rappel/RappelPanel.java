package ma.emsi.cabinet.view.rappel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;

import ma.emsi.cabinet.controller.rappel.RappelController;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.exception.CabinetException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.service.impl.rappel.ModeleMessage;
import ma.emsi.cabinet.service.impl.rappel.RappelServiceImpl;
import ma.emsi.cabinet.view.Ui;
import ma.emsi.cabinet.view.model.rappel.RappelTableModel;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.WrapLayout;

/**
 * Écran « Rappels » (Abdelaziz) : rendez-vous du lendemain, choix du canal (WhatsApp ou SMS) par patient,
 * modèle du message avec aperçu, envoi des rappels cochés. Secrétaire et médecin.
 */
public class RappelPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient RappelController controller;
    private final RappelTableModel modele = new RappelTableModel();
    private final JTable table = new JTable(modele);
    private final JSpinner jour = Ui.selecteurDate(LocalDate.now().plusDays(1));
    private final JComboBox<Canal> canalPourTous = new JComboBox<>(Canal.values());
    private final JButton actualiser = Ui.boutonSecondaire("Actualiser");
    private final JTextArea texteModele = new JTextArea(5, 24);
    private final JTextArea apercu = new JTextArea(5, 24);
    private final JLabel longueur = new JLabel(" ");
    private final JLabel pourQui = new JLabel(" ");
    private final JCheckBox renvoyer = new JCheckBox("Renvoyer aussi aux patients déjà rappelés");
    private final JButton envoyer = Ui.bouton("Envoyer les rappels cochés");
    private final JLabel total = new JLabel(" ");
    private final JLabel message = Ui.message();
    private final Timer delaiApercu;

    public RappelPanel(RappelController controller) {
        this.controller = controller;
        delaiApercu = new Timer(300, e -> mettreAJourApercu());
        delaiApercu.setRepeats(false);
        setLayout(new BorderLayout(0, 14));
        setBackground(Charte.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        add(haut(), BorderLayout.NORTH);
        JPanel centre = new JPanel(new BorderLayout(16, 0));
        centre.setOpaque(false);
        centre.add(tableau(), BorderLayout.CENTER);
        centre.add(carteMessage(), BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
        add(bas(), BorderLayout.SOUTH);
        texteModele.setText(controller.modeleParDefaut());
    }

    private JPanel haut() {
        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        JLabel titre = new JLabel("Rappels de rendez-vous", Theme.symbol(Symbol.PHONE, 26, Charte.PRIMAIRE), JLabel.LEFT);
        titre.setFont(Charte.gras(24));
        titre.setIconTextGap(10);
        JLabel detail = new JLabel("WhatsApp ou SMS, au choix pour chaque patient  •  rendez-vous planifiés ou "
                + "confirmés  •  " + controller.fournisseurSms());
        detail.setForeground(Charte.TEXTE_DOUX);
        titres.add(titre);
        titres.add(detail);
        haut.add(titres, BorderLayout.NORTH);

        PanneauCarte filtres = new PanneauCarte(new WrapLayout(FlowLayout.LEFT, 10, 2), 12);
        filtres.add(etiquette("Rendez-vous du"));
        filtres.add(jour);
        actualiser.setIcon(Theme.symbol(Symbol.REFRESH, 16, Charte.PRIMAIRE));
        actualiser.addActionListener(e -> recharger());
        filtres.add(actualiser);
        filtres.add(Box.createHorizontalStrut(18));
        filtres.add(etiquette("Canal pour tous"));
        filtres.add(canalPourTous);
        JButton appliquer = Ui.boutonSecondaire("Appliquer à la liste");
        appliquer.addActionListener(e -> modele.appliquerCanal((Canal) canalPourTous.getSelectedItem()));
        filtres.add(appliquer);
        haut.add(filtres, BorderLayout.SOUTH);
        return haut;
    }

    private JScrollPane tableau() {
        table.setRowHeight(40);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mettreAJourApercu();
            }
        });
        JComboBox<Canal> choix = new JComboBox<>(Canal.values());
        table.getColumnModel().getColumn(RappelTableModel.COL_CANAL).setCellEditor(new DefaultCellEditor(choix));
        int[] largeurs = {34, 72, 140, 140, 130, 100, 96, 200};
        int[] minimums = {34, 72, 110, 132, 90, 60, 104, 120};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
            table.getColumnModel().getColumn(i).setMinWidth(minimums[i]);
        }
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(1).setMaxWidth(72);
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi, boolean focus,
                                                           int ligne, int colonne) {
                super.getTableCellRendererComponent(t, valeur, choisi, focus, ligne, colonne);
                boolean jamais = "Jamais rappelé".equals(valeur);
                setForeground(choisi ? t.getSelectionForeground() : jamais ? Charte.ORANGE : Charte.VERT);
                setToolTipText(String.valueOf(valeur));
                return this;
            }
        });
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean choisi, boolean focus,
                                                           int ligne, int colonne) {
                super.getTableCellRendererComponent(t, valeur, choisi, focus, ligne, colonne);
                boolean valide = modele.getLigne(t.convertRowIndexToModel(ligne)).rdv().portableValide();
                setForeground(choisi ? t.getSelectionForeground() : valide ? Charte.TEXTE : Charte.ROUGE);
                return this;
            }
        });
        JScrollPane s = new JScrollPane(table);
        s.setPreferredSize(new Dimension(700, 320));
        return s;
    }

    private JComponent carteMessage() {
        PanneauCarte carte = new PanneauCarte(null, 16);
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setPreferredSize(new Dimension(340, 400));
        carte.add(aGauche(titreCarte("Message envoyé")));
        carte.add(Box.createVerticalStrut(6));
        texteModele.setLineWrap(true);
        texteModele.setWrapStyleWord(true);
        texteModele.setFont(Charte.police(Font.PLAIN, 13));
        texteModele.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                delaiApercu.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                delaiApercu.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                delaiApercu.restart();
            }
        });
        JScrollPane zone = new JScrollPane(texteModele);
        carte.add(aGauche(zone));
        carte.add(Box.createVerticalStrut(4));
        JLabel variables = new JLabel("<html>Variables : " + ModeleMessage.VARIABLES + "</html>");
        variables.setFont(Charte.police(Font.PLAIN, 12));
        variables.setForeground(Charte.TEXTE_DOUX);
        carte.add(aGauche(variables));
        JButton retablir = Ui.boutonSecondaire("Rétablir le modèle");
        retablir.addActionListener(e -> texteModele.setText(controller.modeleParDefaut()));
        carte.add(Box.createVerticalStrut(6));
        carte.add(aGauche(retablir));
        carte.add(Box.createVerticalStrut(14));
        carte.add(aGauche(titreCarte("Aperçu")));
        pourQui.setFont(Charte.police(Font.PLAIN, 12));
        pourQui.setForeground(Charte.TEXTE_DOUX);
        carte.add(aGauche(pourQui));
        carte.add(Box.createVerticalStrut(4));
        apercu.setEditable(false);
        apercu.setLineWrap(true);
        apercu.setWrapStyleWord(true);
        apercu.setFont(Charte.police(Font.PLAIN, 13));
        apercu.setBackground(Charte.PRIMAIRE_DOUX);
        apercu.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        carte.add(aGauche(apercu));
        carte.add(Box.createVerticalStrut(4));
        longueur.setFont(Charte.police(Font.BOLD, 12));
        carte.add(aGauche(longueur));
        return carte;
    }

    private JPanel bas() {
        JPanel bas = new JPanel(new BorderLayout(12, 6));
        bas.setOpaque(false);
        JPanel actions = new JPanel(new WrapLayout(FlowLayout.LEFT, 12, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, -12, 0, 0));
        envoyer.setIcon(Theme.symbol(Symbol.EMAIL, 17, Charte.TEXTE_INVERSE));
        envoyer.addActionListener(e -> envoyerCoches());
        renvoyer.setOpaque(false);
        actions.add(envoyer);
        actions.add(renvoyer);
        bas.add(actions, BorderLayout.CENTER);
        total.setForeground(Charte.TEXTE_DOUX);
        bas.add(total, BorderLayout.EAST);
        bas.add(message, BorderLayout.SOUTH);
        return bas;
    }

    private static JLabel titreCarte(String texte) {
        JLabel t = new JLabel(texte);
        t.setFont(Charte.police(Font.BOLD, 15));
        t.setForeground(Charte.TEXTE);
        return t;
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.police(Font.BOLD, 13));
        l.setForeground(Charte.TEXTE_DOUX);
        return l;
    }

    private static JComponent aGauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // ----- Données

    /** Appelé par la fenêtre principale à chaque ouverture de l'écran. */
    public void recharger() {
        recharger(null);
    }

    private void recharger(String reussite) {
        LocalDate j = Ui.lireDate(jour);
        Canal canal = (Canal) canalPourTous.getSelectedItem();
        Ui.executer(actualiser, message, () -> controller.aRappeler(j), liste -> {
            modele.remplacer(liste, canal);
            long rappeles = liste.stream().filter(r -> r.dejaRappele()).count();
            total.setText(liste.size() + " rendez-vous" + (rappeles > 0 ? ", dont " + rappeles + " déjà rappelé(s)" : ""));
            if (!liste.isEmpty()) {
                table.setRowSelectionInterval(0, 0);
            } else {
                pourQui.setText("Aucun rendez-vous à rappeler ce jour-là.");
                apercu.setText("");
                longueur.setText(" ");
            }
            if (reussite != null) {
                Ui.afficherSucces(message, reussite);
            }
        });
    }

    private void mettreAJourApercu() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            return;
        }
        RappelTableModel.Ligne l = modele.getLigne(table.convertRowIndexToModel(ligne));
        pourQui.setText("Pour " + l.rdv().patient() + ", à " + l.rdv().debut().toLocalTime());
        String texte = texteModele.getText();
        executer(() -> controller.apercu(l.rdv().idRdv(), texte), a -> {
            apercu.setText(a.texte());
            longueur.setForeground(a.caracteres() > RappelServiceImpl.MESSAGE_MAX ? Charte.ROUGE : Charte.TEXTE_DOUX);
            longueur.setText(a.caracteres() + " caractères  •  " + a.sms() + " SMS");
        }, e -> {
            apercu.setText("");
            longueur.setForeground(Charte.ROUGE);
            longueur.setText(e instanceof CabinetException ? e.getMessage() : "Aperçu impossible.");
        });
    }

    // ----- Envoi

    /** Envoie les rappels un par un ; pour WhatsApp, attend que la secrétaire ait envoyé avant de passer au suivant. */
    private void envoyerCoches() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        List<RappelTableModel.Ligne> lignes = modele.cochees();
        if (lignes.isEmpty()) {
            message.setForeground(Charte.ROUGE);
            message.setText("Cochez au moins un rendez-vous.");
            return;
        }
        envoyer.setEnabled(false);
        envoyerSuivant(lignes.iterator(), new Bilan(), texteModele.getText(), renvoyer.isSelected());
    }

    private void envoyerSuivant(Iterator<RappelTableModel.Ligne> suite, Bilan bilan, String texte, boolean forcer) {
        if (!suite.hasNext()) {
            terminer(bilan);
            return;
        }
        RappelTableModel.Ligne l = suite.next();
        message.setForeground(Charte.TEXTE_DOUX);
        message.setText("Rappel de " + l.rdv().patient() + " (" + l.canal().libelle() + ")…");
        executer(() -> controller.envoyer(l.rdv().idRdv(), l.canal(), texte, forcer), r -> {
            bilan.resultats.add(r);
            if (r.canal() == Canal.WHATSAPP) {
                ouvrirWhatsApp(r);
                if (suite.hasNext() && !continuerApresWhatsApp(r)) {
                    terminer(bilan);
                    return;
                }
            }
            envoyerSuivant(suite, bilan, texte, forcer);
        }, e -> {
            bilan.erreurs.add(e instanceof CabinetException ? e.getMessage() : l.rdv().patient() + " : " + e);
            envoyerSuivant(suite, bilan, texte, forcer);
        });
    }

    private boolean continuerApresWhatsApp(RappelDto r) {
        Object[] options = {"Suivant", "Arrêter"};
        int choix = JOptionPane.showOptionDialog(this, "WhatsApp est ouvert pour " + r.patient()
                        + " avec le message déjà écrit.\nAppuyez sur Envoyer dans WhatsApp, puis sur « Suivant ».",
                "Rappel WhatsApp", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options,
                options[0]);
        return choix == 0;
    }

    /** Ouvre le lien wa.me dans le navigateur (WhatsApp Web ou l'application) ; sinon le copie. */
    private void ouvrirWhatsApp(RappelDto r) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(r.lienWhatsApp()));
                return;
            }
        } catch (Exception e) {
            // navigateur introuvable : on passe au copier-coller
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(r.lienWhatsApp()), null);
        JOptionPane.showMessageDialog(this, "Impossible d'ouvrir le navigateur sur ce poste.\nLe lien WhatsApp de "
                + r.patient() + " est copié : collez-le dans votre navigateur.", "Rappel WhatsApp",
                JOptionPane.WARNING_MESSAGE);
    }

    private void terminer(Bilan bilan) {
        envoyer.setEnabled(true);
        long sms = bilan.resultats.stream().filter(r -> r.statut() == StatutRappel.ENVOYE).count();
        long whatsapp = bilan.resultats.stream().filter(r -> r.statut() == StatutRappel.OUVERT).count();
        long echecs = bilan.resultats.stream().filter(r -> r.statut() == StatutRappel.ECHEC).count();
        String resume = sms + " SMS envoyé(s), " + whatsapp + " WhatsApp ouvert(s)"
                + (echecs > 0 ? ", " + echecs + " échec(s) du fournisseur" : "");
        if (bilan.erreurs.isEmpty()) {
            recharger(resume + ".");
        } else {
            recharger(null);
            SwingUtilities.invokeLater(() -> {
                message.setForeground(Charte.ROUGE);
                message.setText("<html>" + resume + ". Non envoyés : " + String.join(" ", bilan.erreurs) + "</html>");
            });
        }
    }

    /** Résultats d'une série d'envois. */
    private static final class Bilan {
        private final List<RappelDto> resultats = new ArrayList<>();
        private final List<String> erreurs = new ArrayList<>();
    }

    /** Comme Ui.executer, mais avec une action en cas d'erreur (pour continuer la série d'envois). */
    private static <T> void executer(Callable<T> travail, Consumer<T> succes, Consumer<Throwable> echec) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (ExecutionException e) {
                    echec.accept(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
