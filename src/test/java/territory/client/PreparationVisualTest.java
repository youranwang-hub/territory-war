package territory.client;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import territory.core.*;
import territory.net.Snapshot;

/** Runtime UI fixture. No production account data or network requests. */
public final class PreparationVisualTest {
 static <T> T find(Container c,Class<T> type){for(Component child:c.getComponents()){if(type.isInstance(child))return type.cast(child);if(child instanceof Container nested){T result=find(nested,type);if(result!=null)return result;}}return null;}
 static JButton button(Container c,String prefix){for(Component child:c.getComponents()){if(child instanceof JButton b&&b.getText()!=null&&b.getText().startsWith(prefix))return b;if(child instanceof Container nested){JButton result=button(nested,prefix);if(result!=null)return result;}}return null;}
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  Path out=Path.of("build/preparation-ui");Files.createDirectories(out);JFrame[] frame={null};NetworkApp[] app={null};
  SwingUtilities.invokeAndWait(()->{app[0]=new NetworkApp();app[0].showPlay("PREP");app[0].previewScreen();frame[0]=new JFrame("Territory War · Preparation verification");frame[0].setContentPane(app[0]);});
  try{
   for(boolean random:new boolean[]{false,true})for(int[] size:new int[][]{{1100,800},{1280,900},{1600,900},{850,800}}){
    SwingUtilities.invokeAndWait(()->{
     MapDefinition layout=random?MapGenerator.generate(42):MapDefinition.fixed();var game=new GameEngine(new Random(0),layout);
     Snapshot s=Snapshot.from("B0BC1A","WAITING","等待双方准备 · 蓝方 未准备 / 橙方 已准备",game).namedPlayers("BluePioneer","OrangeRival").lifecycle("fixture",false,"",0,"白银",1187,"黄金",1215);
     app[0].preparation.showSnapshot(s,0,null);find(app[0],MapPanel.class).showMap(layout,false,"已有玩家准备 · 战场配置已锁定");
     frame[0].setSize(size[0],size[1]);frame[0].setVisible(true);frame[0].validate();
    });Thread.sleep(100);
    SwingUtilities.invokeAndWait(()->{try{
     JButton ready=button(app[0],"锁定技能");check(ready!=null&&ready.isShowing(),"Ready action");check(ready.getLocationOnScreen().y+ready.getHeight()<=frame[0].getLocationOnScreen().y+frame[0].getHeight(),"Clipped ready");
     var preview=find(app[0],MapPreviewComponent.class);var rect=preview.battlefield();check(Math.abs(rect.getWidth()/rect.getHeight()-1.5)<.001,"Stretched map");
     BufferedImage image=new BufferedImage(app[0].getWidth(),app[0].getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();app[0].printAll(g);g.dispose();ImageIO.write(image,"png",out.resolve((random?"random-":"fixed-")+size[0]+".png").toFile());
    }catch(Exception e){throw new RuntimeException(e);}});
   }
   SwingUtilities.invokeAndWait(()->{
    frame[0].setSize(1100,800);var map=find(app[0],MapPanel.class);map.showMap(MapDefinition.fixed(),true);button(map,"地图设置").doClick(0);frame[0].validate();
    var apply=button(map,"应用地图");apply.scrollRectToVisible(new Rectangle(0,0,apply.getWidth(),apply.getHeight()));
    try{BufferedImage image=new BufferedImage(app[0].getWidth(),app[0].getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();app[0].printAll(g);g.dispose();ImageIO.write(image,"png",out.resolve("host-settings-1100.png").toFile());}catch(Exception e){throw new RuntimeException(e);}
    check(apply.isShowing()&&apply.isEnabled(),"Host action inaccessible");
   });
   SwingUtilities.invokeAndWait(()->{
    var sent=new ArrayList<String>();var map=new MapPanel(sent::add);map.showMap(MapDefinition.fixed(),true);button(map,"地图设置").doClick(0);button(map,"应用地图").doClick(0);check(sent.equals(java.util.List.of("MAP FIXED")),"Host apply");
    map.showMap(MapGenerator.generate(9),false);check(!button(map,"应用地图").isEnabled(),"Guest edit");button(map,"应用地图").doClick(0);check(sent.size()==1,"Read-only dispatch");
    var game=new GameEngine();var s=Snapshot.from("ROOM","WAITING","等待双方准备 · 蓝方 已准备 / 橙方 未准备",game);check(PreparationPanel.isReady(s,0)&&!PreparationPanel.isReady(s,1),"Readiness separation");check(s.blue().abilities().isEmpty()&&s.orange().abilities().isEmpty(),"Blind loadouts");
   });
  }finally{SwingUtilities.invokeAndWait(()->{app[0].close();frame[0].dispose();});}
  System.out.println("PASS: native fixed/random preparation at four sizes, square cells, accessible ready action, host/guest map controls, readiness and blind loadouts");
 }
}
