package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import territory.core.GameEngine;
import territory.core.Direction;
import territory.net.Snapshot;

/** Optional --desktop uses actual Swing peers; normal mode is suitable for CI. */
public final class ArcadeVisualTest {
    private static final int[][] SIZES={{1100,900},{1280,800},{1600,900}};
    private static GameEngine visualGame(){
        GameEngine game=new GameEngine(new java.util.Random(3));
        // Real movement/capture, rather than recoloring a screenshot or inventing percentages.
        game.update(20.0/6);
        game.blue().request(Direction.DOWN);game.orange().request(Direction.UP);game.update(12.0/6);
        game.blue().request(Direction.LEFT);game.orange().request(Direction.RIGHT);game.update(20.0/6);
        game.blue().request(Direction.UP);game.orange().request(Direction.DOWN);game.update(12.0/6);
        game.update(8.0/6);
        game.blue().request(Direction.RIGHT);game.orange().request(Direction.LEFT);game.update(12.0/6);
        return game;
    }
    private static void layout(Container c){c.invalidate();c.doLayout();for(Component child:c.getComponents())if(child instanceof Container nested)layout(nested);}
    private static void save(JComponent c,Path path)throws Exception{
        // Draw glyphs directly at device resolution. No screenshot bitmap is enlarged.
        double scale=c.getGraphicsConfiguration()==null?1:c.getGraphicsConfiguration().getDefaultTransform().getScaleX();
        BufferedImage image=new BufferedImage((int)Math.ceil(c.getWidth()*scale),(int)Math.ceil(c.getHeight()*scale),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.scale(scale,scale);c.printAll(g);g.dispose();ImageIO.write(image,"png",path.toFile());
    }
    public static void main(String[] args)throws Exception{
        boolean desktop=args.length>0&&args[0].equals("--desktop");Path output=Path.of("build/ui-round2",desktop?"desktop":"after");Files.createDirectories(output);
        NetworkApp[] lobby={null};BattleView[] battle={null};Snapshot[] snapshot={null};JFrame[] window={null};
        SwingUtilities.invokeAndWait(()->{lobby[0]=new NetworkApp();battle[0]=new BattleView();GameEngine game=visualGame();snapshot[0]=Snapshot.from("VISUAL","RUNNING","",game);battle[0].show(snapshot[0],0);if(desktop)window[0]=new JFrame("Territory War · visual verification");});
        try{
            for(int[] size:SIZES)for(int screen=0;screen<3;screen++){
                final int selected=screen;
                SwingUtilities.invokeAndWait(()->{JComponent content=selected==0?lobby[0]:battle[0];if(selected>0)battle[0].show(snapshot[0],selected==2?-1:0);if(desktop){window[0].setContentPane(content);window[0].setSize(size[0],size[1]);window[0].setLocationRelativeTo(null);window[0].setVisible(true);window[0].validate();}else content.setSize(size[0],size[1]);layout(content);});
                if(desktop)Thread.sleep(180);
                Throwable[] failure={null};SwingUtilities.invokeAndWait(()->{
                    try{
                        JComponent content=selected==0?lobby[0]:battle[0];
                        if(desktop&&!window[0].isShowing())throw new AssertionError("Native window is not showing");
                        save(content,output.resolve((selected==0?"lobby-":selected==1?"battle-":"battle-local-")+size[0]+"x"+size[1]+".png"));
                        if(selected>0){
                            for(boolean local:new boolean[]{false,true}){ArenaLayout l=ArenaLayout.fit(content.getWidth(),content.getHeight(),local);Rectangle2D r=l.board();if(Math.abs(r.getWidth()/r.getHeight()-1.5)>1e-9||r.getMinY()<l.top()||r.getMaxY()>l.bottom())throw new AssertionError("Arena overlaps HUD or loses aspect ratio");}
                            for(int slot=0;slot<2;slot++){Rectangle hit=battle[0].skillBounds(0,slot);if(hit==null||hit.intersects(ArenaLayout.fit(content.getWidth(),content.getHeight(),selected==2).board()))throw new AssertionError("Skill hit target overlaps map");}
                        }
                    }catch(Throwable error){failure[0]=error;}
                });if(failure[0]!=null)throw new AssertionError("Visual verification failed",failure[0]);
            }
        }finally{SwingUtilities.invokeAndWait(()->{if(window[0]!=null)window[0].dispose();lobby[0].close();});}
        System.out.println("PASS: "+(desktop?"native Swing window":"offscreen render")+", 1100x900 / 1280x800 / 1600x900, equal-scale arena and independent HUD");
    }
}
