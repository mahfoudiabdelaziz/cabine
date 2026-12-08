package ma.emsi.cabinet.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.geom.*;
import java.math.BigDecimal;
import java.util.List;

/** Présentation Swing/Java2D dédiée au module Dashboard et Charges. */
final class DashboardStyle {
    static final Color INK = new Color(0x10263A), MUTED = new Color(0x526B7D),
        TEAL = new Color(0x008B89), AQUA = new Color(0x00B8AE), PINK = new Color(0xD95F91),
        BG = new Color(0xEDF4F8), LINE = new Color(0xDCE7ED), NAV = new Color(0x043740);
    private DashboardStyle() {}
    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text); l.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size)); l.setForeground(color); return l;
    }
    static JPanel clear(LayoutManager layout) { JPanel p = new JPanel(layout); p.setOpaque(false); return p; }
    static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D a = (Graphics2D)g.create(); smooth(a);
                a.setColor(new Color(0xDCE7ED)); a.fillRoundRect(1, 3, getWidth()-3, getHeight()-3, 22, 22);
                a.setColor(Color.WHITE); a.fillRoundRect(0, 0, getWidth()-3, getHeight()-5, 22, 22);
                a.dispose(); super.paintComponent(g);
            }
        };
        p.setOpaque(false); p.setBorder(BorderFactory.createEmptyBorder(15,16,17,16)); return p;
    }
    static void button(JButton b) {
        b.setBackground(TEAL); b.setForeground(Color.WHITE); b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D a=(Graphics2D)g.create();smooth(a);
                AbstractButton btn=(AbstractButton)c;Color bg=btn.getBackground();
                if(!btn.isEnabled())bg=new Color(0x8DA8AA);else if(btn.getModel().isPressed())bg=bg.darker();else if(btn.getModel().isRollover())bg=bg.brighter();
                a.setColor(bg);a.fillRoundRect(0,0,c.getWidth(),c.getHeight(),14,14);a.dispose();super.paint(g,c);
            }
        });
        b.setContentAreaFilled(false);b.setOpaque(false);b.setRolloverEnabled(true);b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(9,15,9,15)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    static JScrollPane table(JTable t) {
        t.setFillsViewportHeight(true); t.setRowHeight(32); t.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        t.setForeground(INK); t.setBackground(Color.WHITE); t.setGridColor(LINE); t.setShowVerticalLines(false);
        t.setSelectionBackground(new Color(0xDAF3F1)); t.setSelectionForeground(INK);
        t.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12)); t.getTableHeader().setBackground(BG); t.getTableHeader().setForeground(INK);
        t.getTableHeader().setReorderingAllowed(false);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int col) {
                super.getTableCellRendererComponent(table,value,selected,focus,row,col);
                setBorder(BorderFactory.createEmptyBorder(0,8,0,6));
                setBackground(selected ? table.getSelectionBackground() : row%2==0 ? Color.WHITE : new Color(0xF5F9FB));
                setForeground(selected ? table.getSelectionForeground() : INK);
                if (!selected && "ARRIVE".equals(value)) setForeground(new Color(0x008265));
                return this;
            }
        });
        JScrollPane s = new JScrollPane(t); s.setBorder(BorderFactory.createLineBorder(LINE)); s.getViewport().setBackground(Color.WHITE); return s;
    }
    static void smooth(Graphics2D g) { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
    static Icon icon(String name, Color color, int size) {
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
    static JPanel metric(String title,String value,String symbol,Color accent,Color tint) {
        JPanel p=card(new BorderLayout(12,0)); JLabel i=new JLabel(icon(symbol,accent,30),SwingConstants.CENTER); i.setOpaque(true);i.setBackground(tint);i.setPreferredSize(new Dimension(54,54));
        JPanel txt=clear(new GridLayout(2,1,0,4));txt.add(label(title,13,false,MUTED));txt.add(label(value,28,true,INK));p.add(i,BorderLayout.WEST);p.add(txt);return p;
    }
    /** Série obtenue via les services existants, jamais à partir de valeurs fictives. */
    static final class RevenueChart extends JComponent {
        private List<BigDecimal> values=List.of(); private List<String> labels=List.of();
        RevenueChart(){setPreferredSize(new Dimension(340,155));}
        void setData(List<BigDecimal> v,List<String> l){values=List.copyOf(v);labels=List.copyOf(l);repaint();}
        @Override protected void paintComponent(Graphics g){
            Graphics2D a=(Graphics2D)g.create();smooth(a);int w=getWidth(),h=getHeight();a.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,11));
            if(values.isEmpty()){a.setColor(MUTED);a.drawString("Aucune donnée chargée",15,30);a.dispose();return;}
            double max=Math.max(1,values.stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0));max=Math.max(1,Math.ceil(max/4)*4);
            int left=53,right=w-15,top=12,bottom=h-25;if(right<=left||bottom<=top){a.dispose();return;}
            for(int i=0;i<=4;i++){int y=bottom-(bottom-top)*i/4;a.setColor(LINE);a.drawLine(left,y,right,y);a.setColor(MUTED);a.drawString(String.format(java.util.Locale.FRANCE,"%.0f",max*i/4),2,y+4);}
            Path2D line=new Path2D.Double();int[] xs=new int[values.size()],ys=new int[values.size()];
            for(int i=0;i<values.size();i++){xs[i]=values.size()==1?(left+right)/2:left+(right-left)*i/(values.size()-1);ys[i]=bottom-(int)((bottom-top)*Math.max(0,values.get(i).doubleValue())/max);if(i==0)line.moveTo(xs[i],ys[i]);else line.lineTo(xs[i],ys[i]);}
            if(values.size()>1){Path2D area=(Path2D)line.clone();area.lineTo(xs[xs.length-1],bottom);area.lineTo(xs[0],bottom);area.closePath();a.setPaint(new GradientPaint(0,top,new Color(0,184,174,110),0,bottom,new Color(0,184,174,12)));a.fill(area);}
            a.setColor(TEAL);a.setStroke(new BasicStroke(2.5f));a.draw(line);
            for(int i=0;i<xs.length;i++){a.setColor(Color.WHITE);a.fillOval(xs[i]-4,ys[i]-4,8,8);a.setColor(TEAL);a.drawOval(xs[i]-4,ys[i]-4,8,8);a.setColor(MUTED);int sw=a.getFontMetrics().stringWidth(labels.get(i));a.drawString(labels.get(i),Math.max(0,Math.min(w-sw,xs[i]-sw/2)),h-6);}a.dispose();
        }
    }
    static final class FinanceRing extends JComponent {
        private BigDecimal recettes=BigDecimal.ZERO,charges=BigDecimal.ZERO;
        FinanceRing(){setPreferredSize(new Dimension(145,145));}
        void setData(BigDecimal r,BigDecimal c){recettes=r;charges=c;repaint();}
        @Override protected void paintComponent(Graphics g){Graphics2D a=(Graphics2D)g.create();smooth(a);int s=Math.min(getWidth(),getHeight())-18;if(s<10){a.dispose();return;}int x=(getWidth()-s)/2,y=(getHeight()-s)/2;float stroke=Math.max(10,s*.18f);a.setStroke(new BasicStroke(stroke));int d=s-(int)stroke;x+=(int)stroke/2;y+=(int)stroke/2;a.setColor(LINE);a.drawOval(x,y,d,d);double total=recettes.doubleValue()+charges.doubleValue();if(total>0){int angle=(int)Math.round(360*recettes.doubleValue()/total);a.setColor(TEAL);a.drawArc(x,y,d,d,90,-angle);a.setColor(PINK);a.drawArc(x,y,d,d,90-angle,-(360-angle));}a.setColor(INK);a.setFont(new Font(Font.SANS_SERIF,Font.BOLD,13));String t="Bilan";a.drawString(t,(getWidth()-a.getFontMetrics().stringWidth(t))/2,getHeight()/2+4);a.dispose();}
    }
}
