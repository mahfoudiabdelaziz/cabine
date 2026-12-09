package ma.emsi.cabinet.view;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import ma.emsi.cabinet.controller.DashboardController;
import ma.emsi.cabinet.controller.ChargeController;
import ma.emsi.cabinet.dto.response.*;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.view.model.*;
import static ma.emsi.cabinet.view.DashboardStyle.*;

/** BF-33/BF-34 : présentation du tableau de bord, sans SQL ni règle métier dans la vue. */
public class DashboardPanel extends JPanel {
    private final transient DashboardController controller;
    private final transient ChargeController chargeController;
    private final boolean medecin;
    private final JSpinner debut=Ui.selecteurDate(LocalDate.now().withDayOfMonth(1)), fin=Ui.selecteurDate(LocalDate.now());
    private final JButton actualiser=new JButton("Actualiser");
    private final JLabel message=Ui.message(), recettes=label("—",22,true,TEAL), charges=label("—",15,true,INK), solde=label("—",18,true,TEAL);
    private final JPanel cartes=clear(new GridLayout(1,4,12,0));
    private final RendezVousTableModel rendezVous=new RendezVousTableModel(), fileAttente=new RendezVousTableModel();
    private final ChargeTableModel dernieres=new ChargeTableModel();
    private final RevenueChart courbe=new RevenueChart();
    private final FinanceRing anneau=new FinanceRing();
    private boolean pending;
    public DashboardPanel(DashboardController controller, UtilisateurDetailsDto utilisateur) { this(controller,utilisateur,null); }
    public DashboardPanel(DashboardController controller, UtilisateurDetailsDto utilisateur, ChargeController chargeController) {
        this.controller=controller;this.medecin=utilisateur.role()==Role.MEDECIN;this.chargeController=medecin?chargeController:null;
        setLayout(new BorderLayout(0,12));setBackground(BG);Ui.marge(this,18);
        JPanel haut=clear(new BorderLayout(8,4));JPanel headings=clear(new GridLayout(2,1));headings.add(label("Tableau de bord",26,true,INK));headings.add(label("Vue d’ensemble de l’activité du cabinet",13,false,MUTED));haut.add(headings,BorderLayout.WEST);
        JPanel filtres=clear(new FlowLayout(FlowLayout.RIGHT,6,3));filtres.add(label("Du",12,true,MUTED));filtres.add(debut);filtres.add(label("Au",12,true,MUTED));filtres.add(fin);button(actualiser);filtres.add(actualiser);haut.add(filtres,BorderLayout.EAST);haut.add(message,BorderLayout.SOUTH);add(haut,BorderLayout.NORTH);
        JPanel contenu=clear(new BorderLayout(0,12));contenu.add(cartes,BorderLayout.NORTH);metrics(null);
        JPanel zones=clear(new GridLayout(2,1,0,12));JPanel finances=clear(new GridLayout(1,medecin?2:1,12,0));
        JPanel graph=card(new BorderLayout(0,8));JPanel graphHead=clear(new BorderLayout());graphHead.add(label("Évolution des recettes",17,true,INK));graphHead.add(recettes,BorderLayout.EAST);graph.add(graphHead,BorderLayout.NORTH);graph.add(courbe);graph.add(label("MAD · Montants par sous-période (jusqu’à 4)",11,false,MUTED),BorderLayout.SOUTH);finances.add(graph);
        if(medecin){JPanel bilan=card(new BorderLayout(12,8));bilan.add(label("Bilan financier",18,true,INK),BorderLayout.NORTH);bilan.add(anneau,BorderLayout.WEST);JPanel chiffres=clear(new GridLayout(3,1,0,6));chiffres.add(pair("Recettes",recettesBilan,true));chiffres.add(pair("Charges",charges,false));chiffres.add(pair("Solde global",solde,false));bilan.add(chiffres);finances.add(bilan);}
        zones.add(finances);JPanel listes=clear(new GridLayout(1,2,12,0));
        if(medecin&&chargeController!=null){
            JPanel agenda=card(new BorderLayout(0,8));agenda.add(label("Agenda du cabinet",18,true,INK),BorderLayout.NORTH);
            JTabbedPane onglets=new JTabbedPane();onglets.addTab("Rendez-vous",table(new JTable(rendezVous)));onglets.addTab("File d’attente",table(new JTable(fileAttente)));agenda.add(onglets);listes.add(agenda);
            listes.add(liste("Dernières charges",new JTable(dernieres)));
        }else{listes.add(liste("Rendez-vous de la période",new JTable(rendezVous)));listes.add(liste("File d’attente",new JTable(fileAttente)));}
        zones.add(listes);contenu.add(zones);
        JScrollPane scroll=new JScrollPane(contenu);scroll.setBorder(null);scroll.setOpaque(false);scroll.getViewport().setBackground(BG);scroll.getViewport().setOpaque(true);scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);scroll.getVerticalScrollBar().setUnitIncrement(18);contenu.setPreferredSize(new Dimension(760,560));add(scroll);
        actualiser.addActionListener(e->recharger());
    }
    private final JLabel recettesBilan=label("—",15,true,INK);
    private JPanel pair(String name,JLabel value,boolean revenue){JPanel p=clear(new BorderLayout(6,0));p.add(label(name,13,true,MUTED),BorderLayout.WEST);p.add(revenue?recettesBilan:value,BorderLayout.EAST);return p;}
    private static JPanel liste(String titre,JTable t){JPanel p=card(new BorderLayout(0,10));p.add(label(titre,16,true,INK),BorderLayout.NORTH);p.add(table(t));return p;}
    private void metrics(DashboardDto x){cartes.removeAll();cartes.add(metric("Patients actifs",x==null?"—":""+x.patientsActifs(),"people",TEAL,new Color(0xC9F4EE)));cartes.add(metric("Rendez-vous",x==null?"—":""+x.rendezVous(),"calendar",new Color(0x2479C6),new Color(0xDCEEFF)));cartes.add(metric("Patients reçus",x==null?"—":""+x.patientsRecus(),"check",new Color(0x7954C3),new Color(0xE9E0FA)));cartes.add(metric("Consultations",x==null?"—":""+x.consultations(),"tooth",new Color(0xC53A81),new Color(0xFAE1EE)));cartes.getComponent(0).setCursor(Cursor.getDefaultCursor()); ((JComponent)cartes.getComponent(0)).setToolTipText("Total global des patients actifs, indépendamment de la période.");cartes.revalidate();cartes.repaint();}
    private record Lecture(DashboardDto dto,List<BigDecimal> valeurs,List<String> dates,List<ChargeDto> depenses){}
    public void recharger(){
        if(!actualiser.isEnabled()){pending=true;return;}
        try{debut.commitEdit();fin.commitEdit();}catch(java.text.ParseException e){Ui.afficherErreur(message,new ma.emsi.cabinet.exception.ValidationException("Date invalide."));return;}
        LocalDate d=Ui.lireDate(debut),f=Ui.lireDate(fin);
        actualiser.setEnabled(false);message.setText("Chargement…");message.setForeground(MUTED);
        new SwingWorker<Lecture,Void>(){
            protected Lecture doInBackground(){DashboardDto x=controller.charger(d,f);List<BigDecimal> v=new ArrayList<>();List<String> l=new ArrayList<>();long n=ChronoUnit.DAYS.between(d,f)+1;int segments=(int)Math.min(4,n);
                for(int i=0;i<segments;i++){LocalDate a=d.plusDays(n*i/segments),b=d.plusDays(n*(i+1)/segments-1);v.add(segments==1?x.recettes():controller.charger(a,b).recettes());l.add(a.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")));}
                List<ChargeDto> c=x.chargesVisibles()&&chargeController!=null?chargeController.lister(d,f).stream().limit(5).toList():List.of();return new Lecture(x,v,l,c);}
            protected void done(){actualiser.setEnabled(true);try{afficher(get());message.setText(" ");}catch(java.util.concurrent.ExecutionException e){Ui.afficherErreur(message,e.getCause());}catch(InterruptedException e){Thread.currentThread().interrupt();}finally{if(pending){pending=false;recharger();}}}
        }.execute();
    }
    private void afficher(Lecture lecture){DashboardDto x=lecture.dto();metrics(x);recettes.setText(Formats.montant(x.recettes()));recettesBilan.setText(Formats.montant(x.recettes()));courbe.setData(lecture.valeurs(),lecture.dates());if(x.chargesVisibles()){charges.setText(Formats.montant(x.charges()));solde.setText(Formats.montant(x.solde()));solde.setForeground(x.solde().signum()<0?PINK:TEAL);anneau.setData(x.recettes(),x.charges());}else{charges.setText("—");solde.setText("—");anneau.setData(BigDecimal.ZERO,BigDecimal.ZERO);}rendezVous.remplacer(x.listeRendezVous());fileAttente.remplacer(x.fileAttente());dernieres.remplacer(lecture.depenses());}
}
