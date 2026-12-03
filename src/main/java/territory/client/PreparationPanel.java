package territory.client;

import territory.net.Snapshot;
import territory.account.AccountData.Dashboard;
import territory.account.ProgressionService;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Presentation only: never reveals opponents' loadouts or changes room readiness. */
final class PreparationPanel extends JPanel {
    private Snapshot snapshot;
    private int ownSeat,ownLevel;
    private final JLabel context=new JLabel("PRE-MATCH / 01"),room=new JLabel(),waiting=new JLabel("等待双方完成战术装配");
    private final JButton ready;
    private long changedAt;
    private final Timer transition=new Timer(16,e->{float t=Math.min(1,(System.nanoTime()-changedAt)/240_000_000f);waiting.setForeground(DesignTokens.blend(UiTheme.BLUE,UiTheme.MUTED,t));if(t>=1)((Timer)e.getSource()).stop();});
    private final JPanel versus=new JPanel(){@Override protected void paintComponent(Graphics graphics){paintVersus((Graphics2D)graphics);}};
    PreparationPanel(LoadoutPanel loadout,MapPanel map,JButton ready){
        super(new BorderLayout(0,16));this.ready=ready;setName("preparation");setOpaque(false);setBorder(BorderFactory.createEmptyBorder(8,16,8,16));
        JPanel top=new JPanel(new BorderLayout(0,12));top.setOpaque(false);
        JPanel titles=new JPanel(new BorderLayout());titles.setOpaque(false);JPanel title=new JPanel(new GridLayout(2,1,0,0));title.setOpaque(false);context.setFont(UiTheme.font(Font.BOLD,11));context.setForeground(UiTheme.BLUE);title.add(context);JLabel name=new JLabel("战术准备");name.setFont(UiTheme.font(Font.BOLD,28));title.add(name);titles.add(title,BorderLayout.WEST);room.setForeground(UiTheme.MUTED);titles.add(room,BorderLayout.EAST);top.add(titles,BorderLayout.NORTH);
        versus.setOpaque(false);versus.setPreferredSize(new Dimension(600,96));top.add(versus,BorderLayout.CENTER);add(top,BorderLayout.NORTH);
        JPanel body=new JPanel(new GridLayout(1,2,24,16)){
            @Override public void doLayout(){boolean narrow=getWidth()<780;GridLayout grid=(GridLayout)getLayout();int rows=narrow?2:1;if(grid.getRows()!=rows){grid.setRows(rows);grid.setColumns(narrow?1:2);revalidate();}super.doLayout();}
            @Override public Dimension getPreferredSize(){int row=Math.max(340,map.contentHeight());return new Dimension(700,getWidth()>0&&getWidth()<780?Math.max(740,row*2+16):row);}
        };body.setOpaque(false);loadout.setBorder(BorderFactory.createEmptyBorder(0,0,0,0));body.add(loadout);body.add(map);
        JScrollPane scroll=ProfilePanel.scroll(body);scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);scroll.getVerticalScrollBar().setUnitIncrement(24);scroll.setOpaque(false);scroll.getViewport().setOpaque(false);add(scroll,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout(16,0));bottom.setOpaque(false);bottom.setBorder(BorderFactory.createMatteBorder(1,0,0,0,UiTheme.LINE));waiting.setFont(UiTheme.font(Font.PLAIN,13));waiting.setForeground(UiTheme.MUTED);bottom.add(waiting,BorderLayout.CENTER);ready.setText("锁定技能 · 准备出发");ready.setPreferredSize(new Dimension(260,48));bottom.add(ready,BorderLayout.EAST);add(bottom,BorderLayout.SOUTH);addHierarchyListener(e->{if(!isShowing())transition.stop();});
    }
    static boolean isReady(Snapshot s,int side){return s.status().equals("COUNTDOWN")||s.status().equals("RUNNING")||s.message().contains((side==0?"蓝方":"橙方")+" 已准备");}
    void showSnapshot(Snapshot value,int seat,Dashboard data){
        snapshot=value;ownSeat=seat;ownLevel=data==null?0:data.profile().level();
        room.setText("房间 "+value.room()+"  ·  "+(value.ranked()?"竞技对战":"好友对战")+" · "+(int)value.remaining()+" 秒");
        String reason=value.status().equals("COUNTDOWN")?"双方就绪 · 即将开始":(value.onlineMask()&3)!=3?"等待对手加入":isReady(value,seat)?"技能已锁定 · 等待对手准备":"等待双方完成战术装配";
        if(!waiting.getText().equals(reason)&&isShowing()){changedAt=System.nanoTime();transition.restart();}waiting.setText(reason);waiting.setToolTipText(value.message());
        if(value.status().equals("COUNTDOWN")){ready.setText("即将开始");ready.setEnabled(false);}else if(value.status().equals("WAITING")&&isReady(value,seat)){ready.setText("已准备 · 等待对手");ready.setEnabled(false);}
        versus.repaint();
    }
    private void paintVersus(Graphics2D original){
        Graphics2D g=(Graphics2D)original.create();GameArt.quality(g);int w=versus.getWidth(),h=versus.getHeight();
        g.setColor(UiTheme.BLUE);g.fillRoundRect(0,0,w,h,8,8);g.setColor(UiTheme.ORANGE);g.fill(new Rectangle2D.Double(w*.5,0,w*.5,h));
        Path2D split=new Path2D.Double();split.moveTo(w*.5-12,0);split.lineTo(w*.5+20,0);split.lineTo(w*.5-12,h);split.lineTo(w*.5-44,h);split.closePath();g.setColor(UiTheme.INK);g.fill(split);
        g.setColor(Color.WHITE);g.setFont(UiTheme.font(Font.BOLD,23));g.drawString("VS",w/2-28,h/2+8);
        for(int side=0;side<2;side++){
            String name=snapshot==null?"等待玩家":side==0?snapshot.blueName():snapshot.orangeName();boolean online=snapshot!=null&&(snapshot.onlineMask()&(1<<side))!=0;
            int x=side==0?20:w-76;g.setColor(new Color(255,255,255,45));g.fillOval(x,26,48,48);Graphics2D ship=(Graphics2D)g.create();ship.translate(x+24,50);ship.scale(24,24);CosmeticRenderer.paint(ship,"ship_pioneer",Color.WHITE);ship.dispose();
            int tx=side==0?82:w-90;int available=Math.max(60,w/2-140);
            g.setColor(Color.WHITE);g.setFont(UiTheme.font(Font.PLAIN,11));draw(g,side==0?"蓝方 / BLUE":"橙方 / ORANGE",tx,22,side);
            g.setFont(UiTheme.font(Font.BOLD,22));draw(g,ProfilePanel.fit(g,name,available),tx,49,side);
            g.setFont(UiTheme.font(Font.PLAIN,12));String rank=snapshot==null?"":side==0?snapshot.blueRank():snapshot.orangeRank();int elo=snapshot==null?0:side==0?snapshot.blueRating():snapshot.orangeRating();
            String detail=!online?"等待对手加入":(side==ownSeat?"你 · "+(ownLevel>0?"Lv."+ownLevel+" · ":""):"")+(elo>0?rank+" · "+elo+" ELO":"");draw(g,detail,tx,70,side);
            draw(g,!online?"等待加入":snapshot!=null&&isReady(snapshot,side)?"● 已准备":"○ 未准备",tx,89,side);
        }g.dispose();
    }
    private static void draw(Graphics2D g,String text,int x,int y,int side){g.drawString(text,side==0?x:x-g.getFontMetrics().stringWidth(text),y);}
}
