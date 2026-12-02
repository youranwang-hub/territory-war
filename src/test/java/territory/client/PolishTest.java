package territory.client;
import territory.core.*;
import territory.net.Snapshot;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
public final class PolishTest {
    private static void check(boolean b,String text){if(!b)throw new AssertionError(text);}
    private static Snapshot.Pawn death(Snapshot.Pawn p,int count){return new Snapshot.Pawn(p.x(),p.y(),p.direction(),count,p.shield(),p.trail(),p.energy(),p.recovery(),p.haste(),p.slow(),p.trailShield(),p.overload(),p.abilities(),p.feedback(),p.boostCooldown());}
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var growth=new GrowthFeedback(()->{});
            var a=new territory.account.AccountData.Profile("Tester",1185,"白银",1,0,0,0,0,"",java.util.List.of());
            var b=new territory.account.AccountData.Profile("Tester",1215,"黄金",2,1,0,1,1,"",java.util.List.of("FIRST_WIN"));
            growth.observe(new territory.account.AccountData.Dashboard(a,java.util.List.of(),java.util.List.of()));check(growth.pending()==0,"Login must be silent");
            var changed=new territory.account.AccountData.Dashboard(b,java.util.List.of(),java.util.List.of());growth.observe(changed);check(growth.pending()==2,"True rank and achievement deltas");growth.observe(changed);check(growth.pending()==2,"Dashboard deduplication");growth.clear();
            GameEngine game=new GameEngine();Snapshot initial=Snapshot.from("TEST","RUNNING","",game);
            BattlePolish p=new BattlePolish();long now=1_000_000_000L;p.accept(initial,now);
            game.update(.2);Snapshot moved=Snapshot.from("TEST","RUNNING","",game);p.accept(moved,now+50_000_000);
            double end=p.motion[0].x(now+100_000_000);check(end==moved.blue().x(),"Interpolation must settle in 45ms");
            int count=p.effects();p.accept(moved,now+100_000_000);check(count==p.effects(),"Duplicate snapshots must not duplicate effects");
            p.clear();check(p.effects()==0,"Leave must clear effects");p.accept(moved,now+200_000_000);check(p.effects()==0,"Resume must establish baseline");
            BattleView view=new BattleView();view.setSize(1280,900);BufferedImage image=new BufferedImage(1280,900,BufferedImage.TYPE_INT_RGB);
            long[] durations=new long[180];for(int i=0;i<200;i++){game.update(.05);Snapshot s=Snapshot.from("TEST","RUNNING","",game);long start=System.nanoTime();view.show(s,0);Graphics2D g=image.createGraphics();view.paint(g);g.dispose();if(i>=20)durations[i-20]=System.nanoTime()-start;}
            java.util.Arrays.sort(durations);System.out.printf("1280x900 CPU render: median %.2fms, p95 %.2fms (not display FPS)%n",durations[90]/1e6,durations[170]/1e6);
            // Synthetic presentation-only stress fixture: no server or database writes.
            BattlePolish stress=new BattlePolish();stress.accept(initial,now);
            var cells=new java.util.ArrayList<Snapshot.Cell>();for(var c:initial.cells())cells.add(new Snapshot.Cell(c.obstacle()?0:1,c.core(),c.obstacle()));
            var full=new Snapshot(initial.room(),initial.status(),initial.message(),initial.remaining(),java.util.List.copyOf(cells),initial.nodes(),initial.supplies(),initial.blue(),initial.orange(),initial.blueName(),initial.orangeName());
            stress.accept(full,now+50_000_000);check(stress.effects()>2000,"Large capture fixture");
            Graphics2D sg=image.createGraphics();sg.scale(16,16);long startStress=System.nanoTime();for(int k=0;k<100;k++)stress.paint(sg,now+100_000_000+k*5_000_000L);System.out.printf("2400-cell capture effects: %.2fms average (effects only)%n",(System.nanoTime()-startStress)/1e8);for(int k=0;k<50;k++){
                var phase=k%2==0?initial.cells():full.cells();
                var deaths=new Snapshot(initial.room(),initial.status(),initial.message(),initial.remaining(),phase,initial.nodes(),initial.supplies(),death(initial.blue(),k+1),death(initial.orange(),k+1),initial.blueName(),initial.orangeName());
                stress.accept(deaths,now+600_000_000L+k*1_000_000L);check(stress.effects()<=6000,"Burst effect bound");
            }
            stress.paint(sg,now+3_000_000_000L);sg.dispose();check(stress.effects()==0,"Effect expiry");
            view.clearEffects();
        });
        System.out.println("PASS: interpolation settlement, snapshot deduplication, lifecycle and render benchmark");
    }
}
