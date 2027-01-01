package ma.emsi.cabinet.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.geom.*;
import java.math.BigDecimal;
import java.util.List;

import ma.emsi.cabinet.view.theme.BordureArrondie;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauCarte;
import ma.emsi.cabinet.view.theme.Pictos;

/** Présentation Swing/Java2D dédiée au module Dashboard et Charges (couleurs et police : {@link Charte}). */
public final class DashboardStyle {
    static final Color INK = Charte.TEXTE, MUTED = Charte.TEXTE_DOUX,
        TEAL = Charte.PRIMAIRE, AQUA = Charte.DEGRADE_DEBUT, PINK = Charte.ROUGE,
        BG = Charte.FOND, LINE = Charte.BORDURE, NAV = Charte.TEXTE;
    private DashboardStyle() {}
    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text); l.setFont(Charte.police(bold ? Font.BOLD : Font.PLAIN, size)); l.setForeground(color); return l;
    }
    static JPanel clear(LayoutManager layout) { JPanel p = new JPanel(layout); p.setOpaque(false); return p; }
    static JPanel card(LayoutManager layout) { return new PanneauCarte(layout, 18); }
    static void button(JButton b) {
        b.putClientProperty(BoutonUI.VARIANTE, BoutonUI.PRIMAIRE);
        b.setFont(Charte.police(Font.BOLD, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    static JScrollPane table(JTable t) {
        t.setFillsViewportHeight(true); t.setRowHeight(Charte.HAUTEUR_LIGNE_TABLEAU);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int col) {
                super.getTableCellRendererComponent(table,value,selected,focus,row,col);
                setBorder(BorderFactory.createEmptyBorder(0,12,0,12));
                setBackground(selected ? table.getSelectionBackground() : row%2==0 ? Charte.SURFACE : Charte.SURFACE_ALTERNEE);
                setForeground(selected ? table.getSelectionForeground() : INK);
                if (!selected && "ARRIVE".equals(value)) setForeground(Charte.VERT);
                return this;
            }
        });
        JScrollPane s = new JScrollPane(t); s.setBorder(BordureArrondie.zone()); s.getViewport().setBackground(Color.WHITE); return s;
    }
    static void smooth(Graphics2D g) { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
    /** Icône dessinée en traits ; utilisée aussi par l'écran de connexion (view/utilisateur). */
    public static Icon icon(String name, Color color, int size) {
        return new Icon() {
            public int getIconWidth(){return size;} public int getIconHeight(){return size;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                Graphics2D a=(Graphics2D)g.create(); smooth(a); a.translate(x,y); a.scale(size/24.0,size/24.0); a.setColor(color); a.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                switch(name){
                    case "tooth" -> { Path2D p=new Path2D.Double(); p.moveTo(12,5); p.curveTo(3,-1,0,7,5,15); p.curveTo(7,19,7,23,9,21); p.curveTo(11,20,10,14,12,14); p.curveTo(14,14,13,20,15,21); p.curveTo(17,23,17,19,19,15); p.curveTo(24,7,21,-1,12,5); a.draw(p); }
                    case "calendar" -> {a.drawRoundRect(3,5,18,16,3,3);a.drawLine(3,10,21,10);a.drawLine(8,3,8,7);a.drawLine(16,3,16,7);for(int i=0;i<3;i++)for(int j=0;j<2;j++)a.fillOval(7+i*5,13+j*4,2,2);}
                    case "people" -> {a.drawOval(8,3,8,8);a.drawArc(4,12,16,14,0,180);a.drawArc(1,5,7,7,70,180);a.drawArc(16,5,7,7,-70,180);}
                    case "check" -> {a.drawOval(7,2,8,8);a.drawArc(2,11,15,15,0,180);a.drawLine(15,16,18,19);a.drawLine(18,19,23,12);}
                    case "money" -> {a.drawOval(4,3,16,6);a.drawArc(4,7,16,6,180,180);a.drawArc(4,12,16,6,180,180);a.drawArc(4,16,16,6,180,180);a.drawLine(4,6,4,19);a.drawLine(20,6,20,19);}
                    case "logout" -> {a.drawRect(3,4,12,16);a.drawLine(10,12,22,12);a.drawLine(18,8,22,12);a.drawLine(18,16,22,12);}
                    default -> {a.drawRoundRect(3,3,8,8,2,2);a.drawRoundRect(13,3,8,8,2,2);a.drawRoundRect(3,13,8,8,2,2);a.drawRoundRect(13,13,8,8,2,2);}
                } a.dispose();
            }
        };
    }
    /** Carte de statistique : icône sur carré coloré, libellé, valeur, précision. */
    static JPanel metric(String title,String value,String caption,Icon symbol,Color tint) {
        JPanel p=card(new BorderLayout(14,0));
        JLabel i=new JLabel(Pictos.badge(symbol,tint,48));i.setVerticalAlignment(SwingConstants.TOP);p.add(i,BorderLayout.WEST);
        JPanel txt=clear(new GridLayout(3,1,0,1));txt.add(label(title,13,false,MUTED));txt.add(label(value,26,true,INK));txt.add(label(caption,12,false,MUTED));
        p.add(txt);return p;
    }
    /** Série obtenue via les services existants, jamais à partir de valeurs fictives. */
    static final class RevenueChart extends JComponent {
        private List<BigDecimal> values=List.of(); private List<String> labels=List.of();
        RevenueChart(){setPreferredSize(new Dimension(340,190));}
        void setData(List<BigDecimal> v,List<String> l){values=List.copyOf(v);labels=List.copyOf(l);repaint();}
        @Override protected void paintComponent(Graphics g){
            Graphics2D a=(Graphics2D)g.create();smooth(a);int w=getWidth(),h=getHeight();a.setFont(Charte.police(Font.PLAIN,11));
            if(values.isEmpty()){a.setColor(MUTED);a.drawString(ma.emsi.cabinet.view.langue.Traducteur.t("Aucune donnée chargée"),15,30);a.dispose();return;}
            double max=Math.max(1,values.stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0));max=Math.max(1,Math.ceil(max/4)*4);
            int left=58,right=w-18,top=12,bottom=h-26;if(right<=left||bottom<=top){a.dispose();return;}
            Stroke pointille=new BasicStroke(1f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,10f,new float[]{4f,4f},0f);
            for(int i=0;i<=4;i++){int y=bottom-(bottom-top)*i/4;a.setColor(LINE);a.setStroke(i==0?new BasicStroke(1f):pointille);a.drawLine(left,y,right,y);a.setColor(MUTED);String t=String.format(java.util.Locale.FRANCE,"%,.0f",max*i/4);a.drawString(t,left-10-a.getFontMetrics().stringWidth(t),y+4);}
            Path2D line=new Path2D.Double();int[] xs=new int[values.size()],ys=new int[values.size()];
            for(int i=0;i<values.size();i++){xs[i]=values.size()==1?(left+right)/2:left+(right-left)*i/(values.size()-1);ys[i]=bottom-(int)((bottom-top)*Math.max(0,values.get(i).doubleValue())/max);}
            line.moveTo(xs[0],ys[0]);
            for(int i=1;i<xs.length;i++){double cx=(xs[i-1]+xs[i])/2.0;line.curveTo(cx,ys[i-1],cx,ys[i],xs[i],ys[i]);}
            if(values.size()>1){Path2D area=(Path2D)line.clone();area.lineTo(xs[xs.length-1],bottom);area.lineTo(xs[0],bottom);area.closePath();a.setPaint(new GradientPaint(0,top,Charte.alpha(AQUA,90),0,bottom,Charte.alpha(AQUA,6)));a.fill(area);}
            a.setPaint(new GradientPaint(left,0,Charte.DEGRADE_DEBUT,right,0,Charte.DEGRADE_FIN));a.setStroke(new BasicStroke(2.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));a.draw(line);
            for(int i=0;i<xs.length;i++){a.setColor(Color.WHITE);a.fillOval(xs[i]-5,ys[i]-5,10,10);a.setColor(TEAL);a.setStroke(new BasicStroke(2.2f));a.drawOval(xs[i]-5,ys[i]-5,10,10);a.setColor(MUTED);int sw=a.getFontMetrics().stringWidth(labels.get(i));a.drawString(labels.get(i),Math.max(0,Math.min(w-sw,xs[i]-sw/2)),h-6);}a.dispose();
        }
    }
    static final class FinanceRing extends JComponent {
        private BigDecimal recettes=BigDecimal.ZERO,charges=BigDecimal.ZERO;
        FinanceRing(){setPreferredSize(new Dimension(150,150));}
        void setData(BigDecimal r,BigDecimal c){recettes=r;charges=c;repaint();}
        @Override protected void paintComponent(Graphics g){Graphics2D a=(Graphics2D)g.create();smooth(a);int s=Math.min(getWidth(),getHeight())-14;if(s<10){a.dispose();return;}int x=(getWidth()-s)/2,y=(getHeight()-s)/2;float stroke=Math.max(10,s*.14f);a.setStroke(new BasicStroke(stroke,BasicStroke.CAP_BUTT,BasicStroke.JOIN_ROUND));int d=s-(int)stroke;x+=(int)stroke/2;y+=(int)stroke/2;a.setColor(Charte.SURVOL);a.drawOval(x,y,d,d);double total=recettes.doubleValue()+charges.doubleValue();
            if(total>0){int angle=(int)Math.round(360*recettes.doubleValue()/total);a.setColor(TEAL);a.drawArc(x,y,d,d,90,-angle);a.setColor(PINK);a.drawArc(x,y,d,d,90-angle,-(360-angle));}
            String pct=total>0?Math.round(100*recettes.doubleValue()/total)+" %":"—";a.setColor(INK);a.setFont(Charte.police(Font.BOLD,20));a.drawString(pct,(getWidth()-a.getFontMetrics().stringWidth(pct))/2,getHeight()/2+4);
            a.setColor(MUTED);a.setFont(Charte.police(Font.PLAIN,11));String t=ma.emsi.cabinet.view.langue.Traducteur.t("recettes");a.drawString(t,(getWidth()-a.getFontMetrics().stringWidth(t))/2,getHeight()/2+20);a.dispose();}
    }
}
