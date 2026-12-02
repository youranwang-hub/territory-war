package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import territory.core.*;
import territory.net.Snapshot;

/** Exercises player actions rather than asserting widget arrangement. */
public final class UiFlowTest {
    private static JButton button(Container root,String prefix){
        for(Component child:root.getComponents()){
            if(child instanceof JButton b&&b.getText()!=null&&(b.getText().startsWith(prefix)||prefix.equals(b.getAccessibleContext().getAccessibleName())))return b;
            if(child instanceof Container c){JButton found=button(c,prefix);if(found!=null)return found;}
        }return null;
    }
    private static BattleView battle(Container root){for(Component child:root.getComponents()){if(child instanceof BattleView b)return b;if(child instanceof Container c){BattleView found=battle(c);if(found!=null)return found;}}return null;}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void click(BattleView view,int x,int y){view.dispatchEvent(new MouseEvent(view,MouseEvent.MOUSE_RELEASED,1,0,x,y,1,false,MouseEvent.BUTTON1));}
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            LoadoutPanel deck=new LoadoutPanel("Skills");button(deck,"<html><b>寒霜干扰").doClick(0);
            check(!deck.validChoice(),"Duplicate slots accepted");button(deck,"<html><b>轨迹护盾").doClick(0);check(deck.validChoice(),"Cannot replace duplicate slot");
            SkillType before=deck.first();deck.locked(true);button(deck,"<html><b>寒霜干扰").doClick(0);check(deck.first()==before,"Locked deck changed");
            PrototypeApp local=new PrototypeApp();local.frameTimer.stop();BattleView localView=battle(local);
            check(button(local,"设置")!=null&&button(local,"游戏说明")!=null,"Missing secondary information menus");
            JLabel notification=new JLabel();GameMenus.notifications(notification);notification.setText("登录成功");check(!notification.isVisible(),"Routine status remains on screen");notification.setText("操作失败：连接超时");check(notification.isVisible(),"Important failure hidden");notification.setText("资料已更新");check(!notification.isVisible(),"Stale notification remains visible");
            check(!localView.isVisible(),"Local battle visible before preparation");
            button(local,"准备完成").doClick(0);check(localView.isVisible(),"Start action did not enter battle");
            button(local,"暂停对战").doClick(0);check(button(local,"继续对战")!=null,"Pause action did not offer resume");
            button(local,"继续对战").doClick(0);button(local,"重新备战").doClick(0);check(!localView.isVisible(),"Reset did not return to preparation");
            BattleView view=new BattleView();view.setSize(1080,760);view.show(Snapshot.from("TEST","RUNNING","",new GameEngine()),0);
            BufferedImage frame=new BufferedImage(1080,760,BufferedImage.TYPE_INT_RGB);Graphics2D graphics=frame.createGraphics();view.paint(graphics);graphics.dispose();
            int[] casts={0};view.onCast((owner,slot)->{check(owner==0&&slot==0,"Wrong skill target");casts[0]++;});
            Rectangle own=view.skillBounds(0,0);click(view,(int)own.getCenterX(),(int)own.getCenterY());click(view,1,1);check(casts[0]==1,"Click casting must only target own skills");
            view.show(Snapshot.from("TEST","PAUSED","",new GameEngine()),0);click(view,(int)own.getCenterX(),(int)own.getCenterY());check(casts[0]==1,"Paused click cast accepted");
        });System.out.println("PASS: skill selection/locking, local start/pause/reset, own-skill click routing");
    }
}
