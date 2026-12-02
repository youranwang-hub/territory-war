package territory.client;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import territory.core.GameEngine;
import territory.net.Snapshot;
/** Isolated visual fixture, not production player data. */
public final class ResultVisualTest {
    static void layout(Container c){c.doLayout();for(Component x:c.getComponents())if(x instanceof Container child)layout(child);}
    public static void main(String[] args)throws Exception{
        Path out=Path.of("build/match-loop");Files.createDirectories(out);boolean desktop=args.length>0;JFrame[] frame={null};ResultPanel[] p={null};
        SwingUtilities.invokeAndWait(()->{p[0]=new ResultPanel();Snapshot s=Snapshot.from("FIXTURE","FINISHED","测试结算",new GameEngine()).lifecycle("test-result",true,"BLUE",0,"白银",1200,"白银",1200);p[0].showResult(s,0);p[0].skip.doClick(0);if(p[0].skip.isVisible())throw new AssertionError("Skip must hide");if(desktop){frame[0]=new JFrame("Territory War · result verification");frame[0].setIconImages(BrandIcon.windowIcons());frame[0].setContentPane(p[0]);}});
        try{for(int[] size:new int[][]{{1100,800},{1280,900},{1600,900}}){SwingUtilities.invokeAndWait(()->{Snapshot fixture=Snapshot.from("FIXTURE","FINISHED","测试结算",new GameEngine()).lifecycle("test-"+size[0],true,size[0]==1280?"ORANGE":"BLUE",0,"白银",1200,"白银",1200);p[0].showResult(fixture,0);p[0].skip.doClick(0);if(desktop){frame[0].setSize(size[0],size[1]);frame[0].setVisible(true);frame[0].validate();}else p[0].setSize(size[0],size[1]);layout(p[0]);});if(desktop)Thread.sleep(150);SwingUtilities.invokeAndWait(()->{try{BufferedImage img=new BufferedImage(p[0].getWidth(),p[0].getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();p[0].printAll(g);g.dispose();ImageIO.write(img,"png",out.resolve("result-"+size[0]+"x"+size[1]+".png").toFile());if(!p[0].again.isShowing()&&desktop)throw new AssertionError("Primary action hidden");}catch(Exception e){throw new RuntimeException(e);}});}}
        finally{SwingUtilities.invokeAndWait(()->{p[0].stop();if(frame[0]!=null)frame[0].dispose();});}System.out.println("PASS: result scene in three sizes");
    }
}
