package territory.client;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.awt.event.*;

/** Shared custom-painted components; no additional look-and-feel dependency. */
final class UiTheme {
    static final Color BG=DesignTokens.BACKGROUND,INK=DesignTokens.TEXT,MUTED=DesignTokens.SECONDARY,BLUE=DesignTokens.BLUE,ORANGE=DesignTokens.ORANGE,LINE=DesignTokens.BORDER,YELLOW=DesignTokens.ENERGY;
    static Font font(int style,int size){return DesignTokens.font(style,size);}
    private static boolean installed;
    static void install(){
        if(installed)return;installed=true;UIManager.put("LabelUI","territory.client.SmoothLabelUI");
        FontUIResource font=new FontUIResource(font(Font.PLAIN,DesignTokens.BODY));
        for(Object key:java.util.Collections.list(UIManager.getDefaults().keys()))if(key.toString().endsWith(".font"))UIManager.put(key,font);
        UIManager.put("Panel.background",BG);UIManager.put("Label.foreground",INK);UIManager.put("TabbedPane.background",BG);
        UIManager.put("Table.selectionBackground",new Color(231,239,255));UIManager.put("Table.selectionForeground",INK);UIManager.put("TextField.selectionBackground",new Color(219,234,254));
    }
    static void frame(Graphics2D graphics,int x,int y,int width,int height,Color color,int shadow){
        Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);
        if(shadow>0){g.setColor(new Color(15,23,42,8));g.fillRoundRect(x,y+3,width,height,DesignTokens.RADIUS,DesignTokens.RADIUS);}
        g.setColor(color);g.fillRoundRect(x,y,width,height,DesignTokens.RADIUS,DesignTokens.RADIUS);
        g.setColor(LINE);g.setStroke(new BasicStroke(1));g.drawRoundRect(x,y,width-1,height-1,DesignTokens.RADIUS,DesignTokens.RADIUS);g.dispose();
    }
    static void progress(Graphics2D graphics,int x,int y,int width,int height,double fraction,Color fill){
        Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(LINE);g.fillRoundRect(x,y,width,height,height,height);g.setColor(fill);g.fillRoundRect(x,y,(int)(width*Math.max(0,Math.min(1,fraction))),height,height,height);g.dispose();
    }
    static JPanel card(String title){
        JPanel panel=new JPanel(){@Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);frame((Graphics2D)graphics,0,0,getWidth()-1,getHeight()-4,getBackground(),1);}};
        panel.setOpaque(false);panel.setBackground(Color.WHITE);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setBorder(new EmptyBorder(24,24,24,24));
        JLabel heading=new JLabel(title);heading.setFont(font(Font.BOLD,16));heading.setMaximumSize(new Dimension(Integer.MAX_VALUE,28));heading.setAlignmentX(0);panel.add(heading);panel.add(Box.createVerticalStrut(16));return panel;
    }
    static void field(JPanel panel,String label,JComponent input){
        JLabel caption=new JLabel(label);caption.setLabelFor(input);caption.setForeground(MUTED);caption.setAlignmentX(0);panel.add(caption);panel.add(Box.createVerticalStrut(8));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE,44));input.setPreferredSize(new Dimension(200,44));input.setAlignmentX(0);panel.add(input);panel.add(Box.createVerticalStrut(16));
    }
    static void button(JButton button,boolean primary){
        button.putClientProperty("primary",primary);button.setFont(font(Font.BOLD,14));button.setBorder(Boolean.TRUE.equals(button.getClientProperty("compact"))?new EmptyBorder(8,8,8,8):new EmptyBorder(12,16,12,16));button.setFocusPainted(false);button.setRolloverEnabled(true);
        button.setContentAreaFilled(false);button.setOpaque(false);button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));button.setUI(new SoftButtonUI());
    }
    private static final class SoftButtonUI extends BasicButtonUI {
        private float hover;private Timer timer;private JButton button;private MouseAdapter listener;
        @Override public void installUI(JComponent c){super.installUI(c);button=(JButton)c;listener=new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){animate();}@Override public void mouseExited(MouseEvent e){animate();}};button.addMouseListener(listener);}
        private void animate(){if(timer!=null)timer.stop();long start=System.nanoTime();float from=hover,target=button.getModel().isRollover()?1:0;timer=new Timer(16,e->{float p=Math.min(1,(System.nanoTime()-start)/(DesignTokens.HOVER_MS*1_000_000f));hover=from+(target-from)*p;button.repaint();if(p>=1)((Timer)e.getSource()).stop();});timer.start();}
        @Override public void uninstallUI(JComponent c){if(timer!=null)timer.stop();if(listener!=null)c.removeMouseListener(listener);super.uninstallUI(c);}
        @Override public void paint(Graphics graphics,JComponent component){
            Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);boolean primary=Boolean.TRUE.equals(button.getClientProperty("primary")),selected=Boolean.TRUE.equals(button.getClientProperty("selected"));
            boolean hero=Boolean.TRUE.equals(button.getClientProperty("hero"));Color base=hero?Color.WHITE:primary?BLUE:selected?new Color(231,239,255):Boolean.TRUE.equals(button.getClientProperty("navigation"))?BG:Color.WHITE;Color fill=DesignTokens.blend(base,hero?new Color(231,237,255):primary?new Color(29,78,216):new Color(241,245,249),hover);
            if(!button.isEnabled())fill=new Color(235,240,245);if(button.getModel().isPressed())fill=hero?new Color(219,230,255):primary?new Color(30,64,175):new Color(219,234,254);
            int offset=button.getModel().isPressed()?1:0;g.setColor(fill);g.fillRoundRect(0,offset,component.getWidth()-1,component.getHeight()-1-offset,10,10);
            if(!primary&&!Boolean.TRUE.equals(button.getClientProperty("navigation"))){g.setColor(selected?BLUE:LINE);g.drawRoundRect(0,offset,component.getWidth()-1,component.getHeight()-1-offset,10,10);}
            if(button.hasFocus()){g.setColor(BLUE);g.drawRoundRect(2,2,component.getWidth()-5,component.getHeight()-5,8,8);}g.dispose();
            button.setForeground(!button.isEnabled()?MUTED:hero?BLUE:primary?Color.WHITE:selected?BLUE:INK);Graphics2D text=(Graphics2D)graphics.create();GameArt.quality(text);super.paint(text,component);text.dispose();
        }
    }
    static void tabs(JTabbedPane tabs){tabs.setOpaque(true);tabs.setBackground(BG);tabs.setBorder(new EmptyBorder(0,0,0,0));tabs.setFont(font(Font.BOLD,14));tabs.setUI(new BasicTabbedPaneUI(){
        @Override protected int calculateTabAreaHeight(int p,int r,int h){return Boolean.TRUE.equals(tabs.getClientProperty("navigation.hidden"))?0:super.calculateTabAreaHeight(p,r,h);}
        @Override protected void paintTabArea(Graphics g,int p,int i){if(!Boolean.TRUE.equals(tabs.getClientProperty("navigation.hidden")))super.paintTabArea(g,p,i);}
        @Override protected void installDefaults(){super.installDefaults();tabInsets=new Insets(12,16,12,16);contentBorderInsets=new Insets(12,0,0,0);}
        @Override protected void paintTabBackground(Graphics g,int p,int i,int x,int y,int w,int h,boolean s){g.setColor(s?Color.WHITE:BG);g.fillRoundRect(x,y,w,h,10,10);if(s){g.setColor(BLUE);g.fillRect(x+16,y+h-3,w-32,3);}}
        @Override protected void paintTabBorder(Graphics g,int p,int i,int x,int y,int w,int h,boolean s){}
        @Override protected void paintContentBorder(Graphics g,int p,int i){}
    });}
    static void combo(JComboBox<?> combo){
        combo.setBackground(Color.WHITE);combo.setForeground(INK);combo.setBorder(new LineBorder(LINE));combo.setFont(font(Font.PLAIN,14));
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI(){
            @Override protected JButton createArrowButton(){JButton arrow=new JButton(){protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(MUTED);g.setStroke(new BasicStroke(1.5f));int x=getWidth()/2,y=getHeight()/2;g.drawPolyline(new int[]{x-4,x,x+4},new int[]{y-2,y+2,y-2},3);g.dispose();}};arrow.putClientProperty("comboArrow",true);arrow.setBorder(null);arrow.setPreferredSize(new Dimension(28,40));arrow.setOpaque(false);return arrow;}
            @Override public void paintCurrentValueBackground(Graphics g,Rectangle bounds,boolean focus){g.setColor(Color.WHITE);g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);}
        });
    }
    static void polish(Container root){for(Component child:root.getComponents()){
        if(child instanceof JButton b&&!Boolean.TRUE.equals(b.getClientProperty("comboArrow")))button(b,Boolean.TRUE.equals(b.getClientProperty("primary")));
        if(child instanceof JComboBox<?> combo)combo(combo);
        if(child instanceof JTextField f){f.setBackground(Color.WHITE);f.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(8,12,8,12)));}
        if(child instanceof JTable t){t.setRowHeight(44);t.setShowVerticalLines(false);t.setGridColor(LINE);t.setIntercellSpacing(new Dimension(0,1));t.getTableHeader().setBackground(BG);t.getTableHeader().setForeground(MUTED);t.getTableHeader().setPreferredSize(new Dimension(0,44));}
        if(child instanceof JTabbedPane t)tabs(t);if(child instanceof Container c)polish(c);
    }}
}
