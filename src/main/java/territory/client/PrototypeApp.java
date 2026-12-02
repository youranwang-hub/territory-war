package territory.client;

import territory.core.*;
import territory.net.Snapshot;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Map;
import static java.util.Map.entry;

/** Local controls drive the same simulation and snapshot renderer as the TCP server. */
public final class PrototypeApp extends JPanel {
    static {UiTheme.install();}
    private GameEngine game=new GameEngine();
    private boolean paused=true,started;
    private long previous=System.nanoTime();
    final Timer frameTimer;
    private final BattleView view=new BattleView();
    private final LoadoutPanel blue=new LoadoutPanel("蓝方"),orange=new LoadoutPanel("橙方");
    private final JLabel notice=new JLabel("蓝方 WASD · 橙方方向键 · 空格开始/暂停 · R 重开");
    private final AudioController audio=new AudioController(text->SwingUtilities.invokeLater(()->notice.setText(text)));
    private final JPanel screens=new JPanel(new CardLayout());

    private final JButton start=new JButton("准备完成 · 开始对战");
    PrototypeApp(){
        setLayout(new BorderLayout(0,18));setPreferredSize(new Dimension(1280,900));setBorder(BorderFactory.createEmptyBorder(18,24,12,24));
        JPanel header=new JPanel(new BorderLayout());header.setName("appHeader");JLabel brand=new JLabel("本地双人");brand.setFont(UiTheme.font(Font.BOLD,22));header.add(brand,BorderLayout.WEST);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,0));JButton reset=new JButton("重新备战");actions.add(new GameMenus(audio,notice,null,()->{if(started&&!paused){paused=true;refresh();}}));actions.add(reset);actions.add(start);header.add(actions,BorderLayout.EAST);add(header,BorderLayout.NORTH);start.addActionListener(e->toggle());reset.addActionListener(e->reset());
        JPanel prep=ProfilePanel.page("LOCAL DUEL / 同屏对战","各选两个技能，与身边的朋友争夺三分钟的主场。");JPanel decks=new JPanel(new GridLayout(2,1,0,18));decks.add(blue);decks.add(orange);prep.add(decks,BorderLayout.CENTER);

        screens.add(prep,"PREP");screens.add(view,"BATTLE");add(screens,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout());bottom.add(notice,BorderLayout.CENTER);GameMenus.notifications(notice);add(bottom,BorderLayout.SOUTH);
        UiTheme.polish(this);UiTheme.button(start,true);view.onCast((owner,slot)->cast(owner==0?Owner.BLUE:Owner.ORANGE,slot));
        new KeyboardControls(this,Map.ofEntries(
            entry(KeyEvent.VK_W,()->game.blue().request(Direction.UP)),entry(KeyEvent.VK_A,()->game.blue().request(Direction.LEFT)),
            entry(KeyEvent.VK_S,()->game.blue().request(Direction.DOWN)),entry(KeyEvent.VK_D,()->game.blue().request(Direction.RIGHT)),
            entry(KeyEvent.VK_UP,()->game.orange().request(Direction.UP)),entry(KeyEvent.VK_LEFT,()->game.orange().request(Direction.LEFT)),
            entry(KeyEvent.VK_DOWN,()->game.orange().request(Direction.DOWN)),entry(KeyEvent.VK_RIGHT,()->game.orange().request(Direction.RIGHT)),
            entry(KeyEvent.VK_Q,()->cast(Owner.BLUE,0)),entry(KeyEvent.VK_E,()->cast(Owner.BLUE,1)),
            entry(KeyEvent.VK_SHIFT,()->{if(!paused)game.boost(Owner.ORANGE);}),entry(KeyEvent.VK_U,()->cast(Owner.ORANGE,0)),entry(KeyEvent.VK_O,()->cast(Owner.ORANGE,1)),
            entry(KeyEvent.VK_SPACE,()->{if(!paused)game.boost(Owner.BLUE);}),entry(KeyEvent.VK_ENTER,this::toggle),entry(KeyEvent.VK_ESCAPE,this::toggle),entry(KeyEvent.VK_R,this::reset)));
        frameTimer=new Timer(16,e->{
            long now=System.nanoTime();if(!paused){game.update(Math.min((now-previous)/1e9,.1));refresh();}previous=now;
        });frameTimer.start();refresh();
    }
    private void cast(Owner owner,int slot){if(!paused)game.cast(owner,slot);}
    private void toggle(){
        if(game.finished())return;
        if(!started){
            if(!blue.validChoice()||!orange.validChoice()){notice.setText("每位玩家需选择两个不同的技能");return;}
            game.equip(Owner.BLUE,blue.first(),blue.second());game.equip(Owner.ORANGE,orange.first(),orange.second());
            game.lockLoadouts();started=true;blue.locked(true);orange.locked(true);((CardLayout)screens.getLayout()).show(screens,"BATTLE");setFocusable(true);requestFocusInWindow();
        }
        paused=!paused;previous=System.nanoTime();
        start.setText(paused?"继续对战":"暂停对战");notice.setText("");refresh();
    }
    private void reset(){notice.setText("");game=new GameEngine();paused=true;started=false;blue.locked(false);orange.locked(false);start.setText("准备完成 · 开始对战");((CardLayout)screens.getLayout()).show(screens,"PREP");refresh();}
    private void refresh(){
        Snapshot snapshot=Snapshot.from("LOCAL",game.finished()?"FINISHED":paused?"PAUSED":"RUNNING",
            game.finished()?game.message():paused?started?"游戏已暂停 · 按 Enter 或点击继续对战":"选择技能，按 Enter 或点击开始对战":game.message(),game);
        if(game.finished())start.setText("本局已结束");else if(started)start.setText(paused?"继续对战":"暂停对战");
        for(Component c:getComponents())if("appHeader".equals(c.getName()))c.setVisible(paused||game.finished());setBorder(BorderFactory.createEmptyBorder(paused?18:0,paused?24:0,0,paused?24:0));
        view.show(snapshot,-1);audio.observe(snapshot);
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->{
        JFrame frame=new JFrame("领地争夺战 · 本地双人战术版");PrototypeApp panel=new PrototypeApp();
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);frame.setContentPane(panel);
        frame.setIconImages(BrandIcon.windowIcons());frame.setMinimumSize(new Dimension(900,760));frame.pack();frame.setLocationRelativeTo(null);
        frame.addWindowFocusListener(new WindowAdapter(){@Override public void windowLostFocus(WindowEvent e){panel.paused=true;panel.refresh();}});
        frame.addWindowListener(new WindowAdapter(){@Override public void windowClosed(WindowEvent e){panel.frameTimer.stop();panel.audio.close();}});
        frame.setVisible(true);
    });}
}
