package territory.client;

import javax.swing.*;
import java.awt.*;
import territory.core.*;

/** All metadata and terrain are server-confirmed. Editing never mutates the preview locally. */
final class MapPanel extends JPanel {
    private MapDefinition map;
    private final JLabel title=new JLabel("战场预览"),kind=new JLabel(),info=new JLabel("等待服务端地图"),access=new JLabel();
    private final JComboBox<String> mode=new JComboBox<>(new String[]{"固定地图","随机地图"});
    private final JTextField seed=new JTextField("1",12);
    private final JButton apply=new JButton("应用地图"),roll=new JButton("新种子"),details=new JButton("地图设置 ›");
    private final JPanel controls=new JPanel(new GridLayout(2,2,8,8));
    private final MapPreviewComponent preview=new MapPreviewComponent();
    private final boolean configurable;
    private boolean expanded,editable;
    MapPanel(java.util.function.Consumer<String> send){
        super(new BorderLayout(0,10));configurable=send!=null;setOpaque(true);setBackground(Color.WHITE);setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        title.setFont(UiTheme.font(Font.BOLD,17));kind.setForeground(UiTheme.MUTED);kind.setFont(UiTheme.font(Font.PLAIN,12));
        JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);heading.add(title,BorderLayout.WEST);heading.add(kind,BorderLayout.EAST);add(heading,BorderLayout.NORTH);add(preview,BorderLayout.CENTER);
        info.setName("mapMetadata");info.setFont(UiTheme.font(Font.PLAIN,12));info.setForeground(UiTheme.MUTED);seed.setName("mapSeed");mode.setName("mapMode");
        controls.setOpaque(false);controls.add(mode);controls.add(seed);controls.add(roll);controls.add(apply);
        JPanel footer=new JPanel();footer.setOpaque(false);footer.setLayout(new BoxLayout(footer,BoxLayout.Y_AXIS));
        JPanel legend=new JPanel(new BorderLayout(8,0));legend.setOpaque(false);JPanel keys=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));keys.setOpaque(false);String[] names={"出生区","墙体","能源","高价值"};for(int i=0;i<4;i++){JLabel key=new JLabel(names[i],new LegendIcon(i),SwingConstants.LEFT);key.setFont(UiTheme.font(Font.PLAIN,11));key.setForeground(UiTheme.MUTED);keys.add(key);}legend.add(keys,BorderLayout.CENTER);details.putClientProperty("compact",true);legend.add(details,BorderLayout.EAST);footer.add(legend);footer.add(Box.createVerticalStrut(8));footer.add(access);footer.add(Box.createVerticalStrut(8));footer.add(info);footer.add(controls);add(footer,BorderLayout.SOUTH);
        access.setForeground(UiTheme.MUTED);access.setFont(UiTheme.font(Font.PLAIN,12));
        details.addActionListener(e->{expanded=!expanded;visibility();});
        apply.addActionListener(e->{if(!editable||send==null)return;try{send.accept(mode.getSelectedIndex()==0?"MAP FIXED":"MAP RANDOM "+Long.parseLong(seed.getText().trim()));}catch(NumberFormatException invalid){access.setText("种子需为64位整数");}});
        roll.addActionListener(e->{if(editable)seed.setText(Long.toString(new java.util.Random().nextLong()));});
        UiTheme.polish(this);UiTheme.button(apply,true);visibility();
    }
    private record LegendIcon(int type) implements Icon {
        public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
        public void paintIcon(Component c,Graphics original,int x,int y){Graphics2D g=(Graphics2D)original.create();GameArt.quality(g);g.translate(x,y);
            if(type==0){g.setColor(UiTheme.BLUE);g.fillRect(1,3,5,8);g.setColor(UiTheme.ORANGE);g.fillRect(7,3,5,8);}
            else if(type==1){g.setColor(Color.decode("#74859B"));g.fillRect(2,3,10,8);}
            else{g.setColor(DesignTokens.ENERGY);g.fillOval(3,3,8,8);if(type==3){g.setStroke(new BasicStroke(1));g.drawOval(1,1,12,12);}}
            g.dispose();
        }
    }
    int contentHeight(){return expanded&&editable?470:expanded?360:340;}
    private void visibility(){info.setVisible(expanded);controls.setVisible(expanded&&configurable&&editable);details.setText(expanded?"收起详情 ‹":editable?"地图设置 ›":"地图详情 ›");revalidate();repaint();}
    void showMap(MapDefinition layout,boolean canEdit){showMap(layout,canEdit,canEdit?"双方未准备时可配置战场":"由房主配置战场 · 准备后锁定");}
    void showMap(MapDefinition layout,boolean canEdit,String reason){
        boolean changed=!java.util.Objects.equals(map,layout);map=layout;editable=canEdit&&configurable&&layout!=null;
        if(changed&&layout!=null){mode.setSelectedIndex(layout.version().startsWith("fixed")?0:1);seed.setText(Long.toString(layout.seed()));preview.showMap(layout);}
        if(layout==null)preview.showMap(null);
        title.setText(layout==null?"战场预览":layout.version().startsWith("fixed")?"中央走廊":"镜像战场");
        kind.setText(layout==null?"":(layout.version().startsWith("fixed")?"固定地图":"随机地图")+" · 60 × 40");
        info.setText(layout==null?"旧记录未保存初始地图":layout.version()+" · Seed "+layout.seed()+" · "+(2400-layout.obstacles().size())+" 可通行格"+(layout.version().contains("fallback")?" · 固定回退":""));
        info.setToolTipText(info.getText());access.setText(configurable?reason:"初始战场 · 与对局保存数据一致");for(Component c:controls.getComponents())c.setEnabled(editable);visibility();
    }
}
