package territory.core;

public final class BoostTest {
    public static void main(String[] args){
        GameEngine game=new GameEngine();if(game.boost(Owner.BLUE))throw new AssertionError("Boost before start");game.lockLoadouts();double energy=game.blue().energy();
        if(!game.boost(Owner.BLUE)||game.blue().hasteRemaining()!=3||game.blue().boostCooldown()!=8||game.blue().energy()!=energy)throw new AssertionError("Default boost cost or clocks");
        if(game.boost(Owner.BLUE))throw new AssertionError("Cooldown bypass");game.blue().advanceClock(3);if(game.blue().hasteRemaining()!=0||game.blue().boostCooldown()!=5)throw new AssertionError("Duration");game.blue().advanceClock(5);if(!game.boost(Owner.BLUE))throw new AssertionError("Cannot reuse");
        EnergyManager manager=game.energy();Position node=manager.nodes().get(0).position();game.blue().move(node,Direction.RIGHT);int count=manager.nodes().size();if(!manager.collect(game.blue())||manager.nodes().size()!=count-1||manager.collect(game.blue()))throw new AssertionError("Pickup not consumed once");
        System.out.println("PASS: default free boost, duration, cooldown, reuse and one-time map pickup");
    }
}
