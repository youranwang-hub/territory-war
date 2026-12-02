package territory.client;

import territory.core.*;
import territory.net.Snapshot;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Scripted input demonstration, explicitly labelled as such in the final video. */
public final class DemoFrames {
    public static void main(String[] args)throws Exception{
        Path directory=Path.of("build/demo-frames");Files.createDirectories(directory);
        SwingUtilities.invokeAndWait(()->{
            GameEngine game=new GameEngine(new java.util.Random(9));game.lockLoadouts();BattleView view=new BattleView();view.setSize(1100,760);
            for(int frame=0;frame<200;frame++){
                if(frame==7)game.blue().request(Direction.DOWN);if(frame==12)game.blue().request(Direction.LEFT);
                if(frame==19)game.blue().request(Direction.UP);if(frame==24)game.blue().request(Direction.RIGHT);
                if(frame==30)game.cast(Owner.BLUE,0);
                if(frame>40&&frame%25==0)game.blue().request(game.blue().direction().clockwise());
                if(frame%30==0)game.orange().request(game.orange().direction().counterclockwise());
                game.update(.1);view.show(Snapshot.from("DEMO","RUNNING","脚本输入演示 · 圈地、轨迹与技能",game),-1);
                BufferedImage image=new BufferedImage(1100,760,BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();view.paint(g);g.dispose();
                try{ImageIO.write(image,"png",directory.resolve(String.format("frame-%03d.png",frame)).toFile());}catch(java.io.IOException e){throw new RuntimeException(e);}
            }
        });System.out.println("Generated 200 scripted game frames");
    }
}
