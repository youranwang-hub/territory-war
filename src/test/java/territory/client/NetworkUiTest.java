package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import territory.net.*;
import territory.account.SqliteAccountRepository;

/** Real account requests and room snapshots drive the screen changes, using an isolated database. */
public final class NetworkUiTest {
    private static Component find(Container root,String value,boolean name){
        if(root instanceof GameMenus menus){Component setting=find(menus.settings,value,name);if(setting!=null)return setting;}
        for(Component child:root.getComponents()){
            if(name?value.equals(child.getName()):child instanceof JButton b&&value.equals(b.getText()))return child;
            if(child instanceof Container c){Component found=find(c,value,name);if(found!=null)return found;}
        }return null;
    }
    private static void press(NetworkApp app,String label){((JButton)find(app,label,false)).doClick(0);}
    private static void text(NetworkApp app,String name,String value){((JTextField)find(app,name,true)).setText(value);}
    private static void await(BooleanSupplier condition)throws Exception{
        long deadline=System.nanoTime()+10_000_000_000L;
        while(System.nanoTime()<deadline){boolean[] ready={false};SwingUtilities.invokeAndWait(()->ready[0]=condition.getAsBoolean());if(ready[0])return;Thread.sleep(25);}throw new AssertionError("UI state did not arrive");
    }
    private static void layout(Container root){root.invalidate();root.doLayout();for(Component child:root.getComponents())if(child instanceof Container c)layout(c);}
    private static void capture(NetworkApp app,String name){
        app.setSize(1280,900);layout(app);BufferedImage image=new BufferedImage(1280,900,BufferedImage.TYPE_INT_RGB);Graphics2D graphics=image.createGraphics();app.paint(graphics);graphics.dispose();
        try{ImageIO.write(image,"png",Path.of("build",name+".png").toFile());}catch(Exception e){throw new RuntimeException(e);}
    }
    public static void main(String[] args)throws Exception{
        Path database=Files.createTempDirectory("territory-ui-").resolve("test.db");NetworkApp[] app={null};
        try(GameServer server=new GameServer(0,new SqliteAccountRepository(database))){
            Thread serving=new Thread(()->{try{server.serve();}catch(Exception e){if(!Thread.currentThread().isInterrupted())throw new RuntimeException(e);}},"ui-test-server");serving.setDaemon(true);serving.start();
            SwingUtilities.invokeAndWait(()->{app[0]=new NetworkApp();press(app[0],"登录并开始匹配");text(app[0],"serverPort",Integer.toString(server.port()));text(app[0],"username","ColorPilot");text(app[0],"password","UI-test-password-123");press(app[0],"注册并登录");});
            await(()->find(app[0],"开始竞技匹配",false)!=null&&((JButton)find(app[0],"开始竞技匹配",false)).isEnabled());
            SwingUtilities.invokeAndWait(()->{capture(app[0],"ui-live-lobby");press(app[0],"创建好友房间");});
            await(()->((JButton)find(app[0],"锁定技能 · 准备出发",false)).isEnabled()&&find(app[0],"preparation",true).isVisible());
            AtomicReference<String> room=new AtomicReference<>();SwingUtilities.invokeAndWait(()->{room.set(((JTextField)find(app[0],"roomCode",true)).getText());press(app[0],"地图设置 ›");((JComboBox<?>)find(app[0],"mapMode",true)).setSelectedIndex(1);text(app[0],"mapSeed","42");press(app[0],"应用地图");});await(()->((JLabel)find(app[0],"mapMetadata",true)).getText().contains("Seed 42"));SwingUtilities.invokeAndWait(()->capture(app[0],"ui-live-preparation"));
            AccountClient account=new AccountClient("127.0.0.1",server.port());char[] password="UI-test-password-123".toCharArray();account.register("OrangePilot",password);var login=account.login("OrangePilot",password);java.util.Arrays.fill(password,'\0');
            try(GameConnection opponent=new GameConnection("127.0.0.1",server.port(),"JOIN "+room.get(),login.token())){
                AtomicReference<String> state=new AtomicReference<>("");opponent.start(s->state.set(s.status()),message->{});opponent.send("READY");
                SwingUtilities.invokeAndWait(()->press(app[0],"锁定技能 · 准备出发"));await(()->state.get().equals("RUNNING")&&app[0].view.isVisible());
                var roomsField=GameServer.class.getDeclaredField("rooms");roomsField.setAccessible(true);Object activeRoom=((java.util.Map<?,?>)roomsField.get(server)).get(room.get());synchronized(activeRoom){var ef=activeRoom.getClass().getDeclaredField("engine");ef.setAccessible(true);var elapsed=territory.core.GameEngine.class.getDeclaredField("elapsed");elapsed.setAccessible(true);elapsed.setDouble(ef.get(activeRoom),179.99);}
                await(()->app[0].result.isVisible()&&app[0].result.review.isEnabled());
                SwingUtilities.invokeAndWait(()->app[0].result.review.doClick());await(()->app[0].tabs.getSelectedIndex()==5);
                SwingUtilities.invokeAndWait(()->press(app[0],"返回本局结算"));await(()->app[0].tabs.getSelectedIndex()==0&&app[0].result.isVisible());
                SwingUtilities.invokeAndWait(()->{app[0].result.skip.doClick(0);app[0].result.again.doClick();app[0].result.again.doClick();capture(app[0],"ui-live-result");press(app[0],"离开房间");});
                await(()->((JButton)find(app[0],"创建好友房间",false)).isEnabled()&&!app[0].view.isVisible());await(()->state.get().equals("FINISHED"));
            }
            var blueSession=account.login("ColorPilot","UI-test-password-123".toCharArray());
            long settledDeadline=System.nanoTime()+8_000_000_000L;while(account.dashboard(blueSession.token()).history().isEmpty()&&System.nanoTime()<settledDeadline)Thread.sleep(50);
            var earned=account.dashboard(blueSession.token());if(earned.profile().coins()<=0||earned.profile().totalExp()<=0||earned.history().get(0).reward().coins()<=0)throw new AssertionError("Authoritative economy dashboard/reward wire");SwingUtilities.invokeAndWait(()->press(app[0],"刷新资料"));await(()->app[0].analysis.report()!=null);
            SwingUtilities.invokeAndWait(()->{app[0].tabs.setSelectedIndex(2);app[0].profiles.historyList.setSelectedIndex(0);app[0].profiles.historyList.getActionMap().get("report").actionPerformed(new java.awt.event.ActionEvent(app[0],0,"report"));});await(()->app[0].tabs.getSelectedIndex()==5);
            await(()->{JButton exit=(JButton)find(app[0],"退出账号",false);if(!exit.isEnabled())return false;exit.doClick(0);return true;});
            await(()->((JButton)find(app[0],"登录",false)).isEnabled()&&find(app[0],"登录并开始匹配",false)!=null);
        }finally{if(app[0]!=null)SwingUtilities.invokeAndWait(()->app[0].close());}
        System.out.println("PASS: UI registration/login, lobby, friend room, ready/countdown/battle, leave, latest report preload, history-to-analysis navigation and logout with real server");
    }
}
