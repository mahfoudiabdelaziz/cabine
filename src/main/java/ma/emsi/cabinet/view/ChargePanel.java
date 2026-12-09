package ma.emsi.cabinet.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import ma.emsi.cabinet.view.model.Formats;
import static ma.emsi.cabinet.view.DashboardStyle.*;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;

import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.view.model.ChargeTableModel;

/** Écran « Charges » (module d'Aya, BF-32) : saisie d'une dépense et historique sur une période. Médecin seulement. */
public class ChargePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient ChargeController controller;
    private final transient Runnable apresEnregistrement;
    private final JTextField titre = new JTextField(25);
    private final JTextField description = new JTextField(25);
    private final JTextField montant = new JTextField(10);
    private final JSpinner date = Ui.selecteurDate(LocalDate.now());
    private final JButton enregistrer = Ui.bouton("Enregistrer");
    private final JLabel messageSaisie = Ui.message();
    private final JSpinner debut = Ui.selecteurDate(LocalDate.now().withDayOfMonth(1));
    private final JSpinner fin = Ui.selecteurDate(LocalDate.now());
    private final JButton actualiser = Ui.bouton("Actualiser");
    private final JLabel messageHistorique = Ui.message();
    private final ChargeTableModel modele = new ChargeTableModel();
    private final JLabel total = label("—", 24, true, TEAL);
    private boolean pending;

    /** @param apresEnregistrement action après un ajout réussi (ex. recharger le tableau de bord) */
    public ChargePanel(ChargeController controller, Runnable apresEnregistrement) {
        this.controller = controller;
        this.apresEnregistrement = apresEnregistrement;
        setLayout(new BorderLayout(0, 16));
        setBackground(BG); Ui.marge(this, 18);
        JPanel haut=clear(new GridLayout(2,1));
        haut.add(label("Charges du cabinet",26,true,INK));
        haut.add(label("Enregistrez vos dépenses et suivez leur historique.",13,false,MUTED));
        add(haut,BorderLayout.NORTH);
        JPanel contenu=clear(new BorderLayout(14,0));
        JPanel formulaire=card(new BorderLayout(0,14));
        formulaire.setPreferredSize(new Dimension(310,420));
        JLabel titreForm=label("Nouvelle dépense",19,true,INK);
        titreForm.setIcon(icon("money",TEAL,26));titreForm.setIconTextGap(8);formulaire.add(titreForm,BorderLayout.NORTH);
        JPanel champs=clear(new GridBagLayout());GridBagConstraints g=new GridBagConstraints();
        g.insets=new Insets(5,0,6,0);g.anchor=GridBagConstraints.WEST;g.fill=GridBagConstraints.HORIZONTAL;g.weightx=1;
        ligne(champs,g,0,"Titre *",titre);ligne(champs,g,2,"Description",description);ligne(champs,g,4,"Montant (MAD) *",montant);ligne(champs,g,6,"Date *",date);
        for(JTextField champ:new JTextField[]{titre,description,montant}){champ.setColumns(16);champ.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),BorderFactory.createEmptyBorder(9,8,9,8)));}
        button(enregistrer);g.gridx=0;g.gridy=8;g.insets=new Insets(14,0,6,0);champs.add(enregistrer,g);
        g.gridy=9;g.insets=new Insets(4,0,4,0);messageSaisie.setPreferredSize(new Dimension(260,42));champs.add(messageSaisie,g);
        g.gridy=10;g.weighty=1;champs.add(clear(new BorderLayout()),g);
        formulaire.add(champs,BorderLayout.CENTER);contenu.add(formulaire,BorderLayout.WEST);
        JPanel historique=card(new BorderLayout(0,12));
        JPanel enTete=clear(new BorderLayout(0,7));enTete.add(label("Historique des charges",19,true,INK),BorderLayout.NORTH);
        JPanel filtres=clear(new FlowLayout(FlowLayout.LEFT,6,0));filtres.add(label("Du",12,true,MUTED));filtres.add(debut);filtres.add(label("Au",12,true,MUTED));filtres.add(fin);button(actualiser);filtres.add(actualiser);enTete.add(filtres,BorderLayout.CENTER);enTete.add(messageHistorique,BorderLayout.SOUTH);historique.add(enTete,BorderLayout.NORTH);
        JTable table=new JTable(modele);historique.add(table(table),BorderLayout.CENTER);
        JPanel pied=clear(new BorderLayout());pied.add(label("Total des charges de la période",14,true,MUTED));pied.add(total,BorderLayout.EAST);historique.add(pied,BorderLayout.SOUTH);contenu.add(historique,BorderLayout.CENTER);add(contenu,BorderLayout.CENTER);

        enregistrer.addActionListener(e -> enregistrer());
        actualiser.addActionListener(e -> recharger());
    }

    public void recharger() {
        if (!actualiser.isEnabled()) { pending = true; return; }
        try { debut.commitEdit(); fin.commitEdit(); } catch (java.text.ParseException e) { Ui.afficherErreur(messageHistorique,new ma.emsi.cabinet.exception.ValidationException("Date invalide.")); return; }
        LocalDate d = Ui.lireDate(debut);
        LocalDate f = Ui.lireDate(fin);
        actualiser.setEnabled(false); messageHistorique.setForeground(MUTED); messageHistorique.setText("Chargement…");
        new javax.swing.SwingWorker<java.util.List<ma.emsi.cabinet.dto.response.ChargeDto>,Void>() {
            protected java.util.List<ma.emsi.cabinet.dto.response.ChargeDto> doInBackground(){return controller.lister(d,f);}
            protected void done(){actualiser.setEnabled(true);try{var lignes=get();modele.remplacer(lignes);total.setText(Formats.montant(lignes.stream().map(ma.emsi.cabinet.dto.response.ChargeDto::montant).reduce(BigDecimal.ZERO,BigDecimal::add)));messageHistorique.setText(" ");}catch(java.util.concurrent.ExecutionException e){Ui.afficherErreur(messageHistorique,e.getCause());}catch(InterruptedException e){Thread.currentThread().interrupt();}finally{if(pending){pending=false;recharger();}}}
        }.execute();
    }

    private void enregistrer() {
        String t = titre.getText();
        String desc = description.getText();
        String m = montant.getText();
        try { date.commitEdit(); } catch (java.text.ParseException e) { Ui.afficherErreur(messageSaisie,new ma.emsi.cabinet.exception.ValidationException("Date invalide.")); return; }
        LocalDate jour = Ui.lireDate(date);
        Ui.executer(enregistrer, messageSaisie, () -> controller.ajouter(t, desc, m, jour), charge -> {
            titre.setText("");
            description.setText("");
            montant.setText("");
            Ui.afficherSucces(messageSaisie, "Dépense « " + charge.titre() + " » enregistrée.");
            recharger();
            apresEnregistrement.run();
        });
    }

    private static void ligne(JPanel p, GridBagConstraints g, int y, String libelle, java.awt.Component champ) {
        g.gridx = 0;
        g.gridy = y;
        p.add(label(libelle,13,true,MUTED), g);
        g.gridy = y + 1;
        p.add(champ, g);
    }
}
