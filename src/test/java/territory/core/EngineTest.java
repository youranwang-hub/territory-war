package territory.core;

import java.util.Random;

public final class EngineTest {
    private static void check(boolean value,String message) {
        if(!value) throw new AssertionError(message);
    }
    private static void move(GameEngine g,Direction d,int cells) {
        g.blue().request(d);g.update(cells/6.0);
    }
    public static void main(String[] args) {
        GameEngine g=new GameEngine();
        check(g.map().count(Owner.BLUE)==25,"Initial territory");
        g.update(0.1); check(g.blue().position().equals(new Position(5,20)),"Movement accumulator");
        g.update(1.0/6-0.1);check(g.blue().position().equals(new Position(6,20)),"Six cells per second");
        g=new GameEngine();
        move(g,Direction.RIGHT,4);move(g,Direction.DOWN,3);move(g,Direction.LEFT,4);move(g,Direction.UP,3);
        check(g.map().count(Owner.BLUE)>25,"Gameplay closes territory loop");
        check(g.blue().trail().isEmpty(),"Closure clears trail");
        g=new GameEngine();
        move(g,Direction.RIGHT,5);move(g,Direction.DOWN,2);move(g,Direction.LEFT,2);move(g,Direction.UP,2);
        check(g.blue().deaths()==1,"Self crossing kills player");
        check(g.blue().position().equals(new Position(5,20)),"Death returns to spawn");
        check(g.map().count(Owner.BLUE)==22,"Death erodes ceil(25/10)");
        check(g.blue().protectedNow(),"Respawn protection starts");
        Random random=new Random(42);
        for(int match=0;match<12;match++) {
            g=new GameEngine();
            for(int i=0;i<1081;i++) {
                if(i%3==0) {
                    g.blue().request(Direction.values()[random.nextInt(4)]);
                    g.orange().request(Direction.values()[random.nextInt(4)]);
                }
                g.update(1.0/6);
                check(g.map().passable(g.blue().position()),"Blue stays on map");
                check(g.map().passable(g.orange().position()),"Orange stays on map");
            }
            check(g.finished(),"Time limit finishes match");
            Position end=g.blue().position();g.update(1);
            check(end.equals(g.blue().position()),"Finished game stops simulation");
        }
        System.out.println("PASS: engine movement, capture, death and 12 seeded full matches");
    }
}
