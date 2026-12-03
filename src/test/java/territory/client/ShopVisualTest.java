package territory.client;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;
import territory.account.AccountData.*;
/** Synthetic UI-only fixture; no production data or network writes. */
public final class ShopVisualTest {
 static void capture(JComponent panel,Path file)throws Exception{
  var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
  var g=image.createGraphics();panel.printAll(g);g.dispose();ImageIO.write(image,"png",file.toFile());
 }
 public static void main(String[] args)throws Exception{
  Path out=Path.of("build/shop-ui");Files.createDirectories(out);
  JFrame[] frame={null};NetworkApp[] app={null};
  SwingUtilities.invokeAndWait(()->{
   app[0]=new NetworkApp();
   var p=new Profile("PreviewPilot",1200,"黄金",0,0,0,0,0,"NONE",java.util.List.of(),1000,0);
   app[0].shop.show(new Dashboard(p,java.util.List.of(),java.util.List.of(),ShopState.defaults()));
   app[0].tabs.setSelectedIndex(6);app[0].previewScreen();
   frame[0]=new JFrame("Territory War · Collection layout verification");frame[0].setContentPane(app[0]);
  });
  try{
   for(int[] size:new int[][]{{1100,800},{1280,900},{1600,900}}){
    SwingUtilities.invokeAndWait(()->{frame[0].setSize(size[0],size[1]);frame[0].setVisible(true);frame[0].validate();});
    Thread.sleep(150);
    SwingUtilities.invokeAndWait(()->{try{
     if(!app[0].shop.buy.isShowing()||!app[0].shop.animationRunning())throw new AssertionError("Missing action or animation");
     capture(app[0],out.resolve("shop-"+size[0]+".png"));
    }catch(Exception e){throw new RuntimeException(e);}});
   }
   SwingUtilities.invokeAndWait(()->{
    app[0].tabs.setSelectedIndex(0);
    if(app[0].shop.animationRunning())throw new AssertionError("Hidden shop animation");
    app[0].tabs.setSelectedIndex(6);
    if(!app[0].shop.animationRunning())throw new AssertionError("Reopened shop animation");
   });
  }finally{SwingUtilities.invokeAndWait(()->{app[0].close();frame[0].dispose();});}
  if(app[0].shop.animationRunning())throw new AssertionError("Preview timer leaked");
  System.out.println("PASS: full application shop at 1100x800 / 1280x900 / 1600x900, navigation, action visibility, hide/reopen/dispose timer lifecycle");
 }
}
