package territory.core;

import java.util.*;

public final class TacticsTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void near(double expected,double actual,String message){check(Math.abs(expected-actual)<1e-7,message+": "+actual);}
    private static GameEngine game(SkillType first,SkillType second){
        GameEngine g=new GameEngine(new Random(7));g.equip(Owner.BLUE,first,second);g.lockLoadouts();return g;
    }
    public static void main(String[] args){
        GameEngine g=new GameEngine();
        check(!g.cast(Owner.BLUE,0),"Cannot cast in preparation");
        try{g.equip(Owner.BLUE,SkillType.HASTE,SkillType.HASTE);throw new AssertionError("Duplicate skills allowed");}
        catch(IllegalArgumentException expected){}
        g.lockLoadouts();check(!g.equip(Owner.BLUE,SkillType.FROST,SkillType.RETREAT),"Loadout locked");
        near(20,g.blue().energy(),"Initial energy");
        check(g.cast(Owner.BLUE,0),"Haste casts");near(0,g.blue().energy(),"Haste costs 20");
        near(9,g.blue().speed(),"Haste increases speed 50 percent");
        check(!g.cast(Owner.BLUE,0),"Cooldown rejects repeated cast");near(8,g.blue().cooldown(0),"Rejected cast leaves cooldown");
        g.update(1);check(g.blue().position().equals(new Position(14,20)),"Haste moves nine grid cells without skipping");
        near(1,g.blue().energy(),"Base restoration per second");
        g.update(2);near(6,g.blue().speed(),"Haste expires at three seconds");
        near(5,g.blue().cooldown(0),"Cooldown follows simulation time");
        g.blue().advanceClock(5);near(0,g.blue().cooldown(0),"Cooldown reaches zero");
        double before=g.blue().energy();check(!g.cast(Owner.BLUE,1),"Shield rejects insufficient energy");
        near(before,g.blue().energy(),"Failed cast does not spend");near(0,g.blue().cooldown(1),"Failed cast does not start cooldown");

        g=game(SkillType.FROST,SkillType.OVERLOAD);g.blue().gainEnergy(80);
        check(!g.cast(Owner.BLUE,0),"Frost rejects out-of-range enemy");near(100,g.blue().energy(),"Range rejection preserves energy");
        g.blue().move(new Position(10,10),Direction.RIGHT);g.orange().move(new Position(14,10),Direction.LEFT);
        check(g.cast(Owner.BLUE,0),"Frost hits nearby enemy");near(3.6,g.orange().speed(),"Frost slows forty percent");
        g.orange().haste=3;near(5.4,g.orange().speed(),"Haste and frost multiply");
        g.orange().advanceClock(3);near(6,g.orange().speed(),"Frost and haste expire");
        GameEngine independent=new GameEngine();independent.orange().haste=3;
        independent.blue().request(Direction.UP);independent.update(1.0/6);
        check(independent.blue().position().equals(new Position(5,19)),"Faster opponent's move preserves pending slower player's turn");

        g=game(SkillType.RETREAT,SkillType.SHIELD);g.blue().gainEnergy(80);
        g.update(.5);check(!g.blue().trail().isEmpty(),"Trail exists before retreat");
        int area=g.map().count(Owner.BLUE);check(g.cast(Owner.BLUE,0),"Retreat casts");
        check(g.blue().position().equals(new Position(5,20)),"Retreat returns to core");
        check(g.blue().trail().isEmpty()&&g.blue().deaths()==0,"Retreat abandons trail without death");
        check(g.map().count(Owner.BLUE)==area&&!g.blue().protectedNow(),"Retreat has no erosion or free protection");

        g=game(SkillType.SHIELD,SkillType.HASTE);g.blue().gainEnergy(80);
        g.blue().move(new Position(10,20),Direction.RIGHT);
        g.blue().startTrail(new Position(7,20));g.blue().appendTrail(new Position(8,20));
        g.blue().appendTrail(new Position(9,20));g.blue().appendTrail(new Position(10,20));
        g.orange().move(new Position(9,19),Direction.DOWN);
        check(g.cast(Owner.BLUE,0),"Shield casts");g.update(1.0/6);
        check(g.blue().deaths()==0&&g.blue().shieldRemaining()==0,"Shield absorbs exactly one enemy cut");
        g.orange().request(Direction.LEFT);g.update(1.0/6);
        check(g.blue().deaths()==1,"Second cut kills after shield consumed");
        check(g.blue().cooldown(0)>0&&g.blue().shieldRemaining()==0,"Death retains cooldown and clears active effects");

        g=game(SkillType.SHIELD,SkillType.HASTE);g.blue().gainEnergy(80);g.cast(Owner.BLUE,0);
        g.blue().move(new Position(9,21),Direction.UP);g.blue().startTrail(new Position(7,20));
        g.blue().appendTrail(new Position(8,20));g.blue().appendTrail(new Position(9,20));g.blue().appendTrail(new Position(9,21));
        g.update(1.0/6);check(g.blue().deaths()==1,"Trail shield does not prevent self collision");

        g=game(SkillType.OVERLOAD,SkillType.HASTE);near(1,g.energy().recovery(g.map(),g.blue()),"No nodes base income");
        for(var node:g.energy().nodes())g.map().setOwner(node.position(),Owner.BLUE);
        near(5,g.energy().recovery(g.map(),g.blue()),"All nodes use diminishing returns");
        check(g.cast(Owner.BLUE,0),"Overload casts");near(9,g.energy().recovery(g.map(),g.blue()),"Overload doubles node income only");
        g.map().setOwner(g.energy().nodes().get(4).position(),Owner.ORANGE);
        near(7,g.energy().recovery(g.map(),g.blue()),"Node invasion updates income immediately");
        g.blue().advanceClock(10);near(4,g.energy().recovery(g.map(),g.blue()),"Overload expires");
        g.blue().gainEnergy(1000);near(100,g.blue().energy(),"Energy capped");

        g=new GameEngine(new Random(42));EnergyManager energy=g.energy();
        energy.update(g.map(),g.blue(),g.orange(),15);check(energy.supplies().size()==1,"First supply spawns after interval");
        energy.update(g.map(),g.blue(),g.orange(),15);energy.update(g.map(),g.blue(),g.orange(),15);
        check(energy.supplies().size()==2,"Supply cap is two");
        for(Position p:energy.supplies())check(g.map().passable(p)&&g.map().ownerAt(p)==Owner.NONE&&energy.nodes().stream().noneMatch(n->n.position().equals(p)),"Supply occupies legal empty space");
        Position supply=energy.supplies().iterator().next();Player collector=new Player(Owner.BLUE,supply,Direction.RIGHT);
        energy.collect(collector);near(35,collector.energy(),"Pickup grants fifteen energy");
        energy.collect(collector);near(35,collector.energy(),"Pickup cannot be collected twice");
        check(energy.supplies().size()==1,"Collected supply removed");
        GameEngine paced=new GameEngine(new Random(4));
        for(int i=0;i<900;i++)paced.energy().update(paced.map(),paced.blue(),paced.orange(),1.0/60);
        check(paced.energy().supplies().size()==1,"Fixed-step supply spawns once at fifteen seconds");
        paced.energy().update(paced.map(),paced.blue(),paced.orange(),1.0/60);
        check(paced.energy().supplies().size()==1,"Floating-point boundary does not double-spawn next frame");
        GameEngine full=new GameEngine(new Random(1));
        for(Position p:full.map().cells())if(full.map().passable(p)&&full.map().coreAt(p)==Owner.NONE)full.map().setOwner(p,Owner.BLUE);
        full.energy().update(full.map(),full.blue(),full.orange(),15);
        check(full.energy().supplies().isEmpty(),"No legal spawn space terminates safely");
        System.out.println("PASS: "+checks+" tactical checks: five skills, costs, cooldowns, collisions, nodes and supplies");
    }
}
