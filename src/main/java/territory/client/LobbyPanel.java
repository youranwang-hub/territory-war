package territory.client;

import javax.swing.*;
import java.awt.*;
import territory.account.AccountData.Profile;

/** Arcade landing screen. Match action belongs to the hero, not a dashboard tile. */
final class LobbyPanel extends JPanel {
    private final JButton match;
    private boolean signedIn;
    LobbyPanel(JButton match,JButton create,JButton join,JTextField room,Runnable signIn,Runnable guide){
        super(new BorderLayout(0,24));this.match=match;setOpaque(false);
        JPanel hero=new JPanel(new GridBagLayout()){
            @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(UiTheme.BLUE);g.fillRoundRect(0,0,getWidth(),getHeight(),20,20);g.dispose();}
        };hero.setOpaque(false);hero.setBorder(BorderFactory.createEmptyBorder(32,40,32,32));
        JPanel copy=new JPanel();copy.setOpaque(false);copy.setLayout(new BoxLayout(copy,BoxLayout.Y_AXIS));
        JLabel eyebrow=new JLabel("RANKED MATCH / 01");eyebrow.setForeground(new Color(212,224,255));eyebrow.setFont(UiTheme.font(Font.BOLD,13));copy.add(eyebrow);copy.add(Box.createVerticalStrut(16));
        JLabel title=new JLabel("<html>每一条轨迹，<br>都是新的疆界。</html>");title.setForeground(Color.WHITE);title.setFont(UiTheme.font(Font.BOLD,36));copy.add(title);copy.add(Box.createVerticalStrut(16));JLabel detail=new JLabel("双人实时竞技 · 180 秒领地争夺");detail.setForeground(new Color(223,231,255));detail.setFont(UiTheme.font(Font.PLAIN,15));copy.add(detail);copy.add(Box.createVerticalStrut(24));
        match.setPreferredSize(new Dimension(248,56));match.setMaximumSize(new Dimension(248,56));match.setAlignmentX(0);match.putClientProperty("hero",true);copy.add(match);
        GridBagConstraints c=new GridBagConstraints();c.gridx=0;c.gridy=0;c.weightx=.48;c.weighty=1;c.fill=GridBagConstraints.BOTH;hero.add(copy,c);c.gridx=1;c.weightx=.52;c.insets=new Insets(0,24,0,0);hero.add(new GameArt(false,true),c);hero.setPreferredSize(new Dimension(0,420));hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,420));
        JPanel secondary=new JPanel(new GridLayout(1,3,16,0));secondary.setOpaque(false);secondary.setPreferredSize(new Dimension(0,128));
        JPanel createEntry=entry("CREATE ROOM",create);secondary.add(createEntry);
        JPanel joinEntry=entry("JOIN ROOM",join);room.setToolTipText("输入六位房间号");room.setPreferredSize(new Dimension(104,36));JPanel joinRow=new JPanel(new BorderLayout(8,0));joinRow.setOpaque(false);joinEntry.remove(join);joinRow.add(room,BorderLayout.CENTER);joinRow.add(join,BorderLayout.EAST);joinEntry.add(joinRow,BorderLayout.CENTER);secondary.add(joinEntry);
        JButton how=new JButton("玩法指南  →");how.addActionListener(e->guide.run());secondary.add(entry("HOW TO PLAY",how));secondary.setMaximumSize(new Dimension(Integer.MAX_VALUE,128));JPanel stack=new JPanel();stack.setOpaque(false);stack.setLayout(new BoxLayout(stack,BoxLayout.Y_AXIS));stack.add(hero);stack.add(Box.createVerticalStrut(24));stack.add(secondary);stack.add(Box.createVerticalGlue());add(stack,BorderLayout.CENTER);
    }
    private JPanel entry(String caption,JButton action){JPanel panel=new JPanel(new BorderLayout(0,8));panel.setBackground(Color.WHITE);panel.setBorder(BorderFactory.createEmptyBorder(20,24,20,24));JLabel label=new JLabel(caption);label.setForeground(UiTheme.MUTED);label.setFont(UiTheme.font(Font.PLAIN,12));panel.add(label,BorderLayout.NORTH);panel.add(action,BorderLayout.CENTER);return panel;}
    void profile(Profile profile){signedIn=true;}
    boolean signedIn(){return signedIn;}
}