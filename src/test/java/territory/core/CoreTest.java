package territory.core;

import java.util.*;

/** Dependency-free regression suite; failures always throw, without requiring -ea. */
public final class CoreTest {
    private static int checks;
    private static final TerritoryManager rules = new TerritoryManager();
    private static Position p(int x, int y) { return new Position(x,y); }
    private static void check(boolean ok, String message) {
        checks++; if (!ok) throw new AssertionError(message);
    }
    private static List<Position> loop() {
        return List.of(p(2,2),p(3,2),p(4,2),p(4,3),p(4,4),p(3,4),p(2,4));
    }
    private static GameMap fixture() {
        GameMap m = new GameMap(9,9);
        for (int y=2;y<=4;y++) m.setOwner(p(2,y),Owner.BLUE);
        return m;
    }
    public static void main(String[] args) {
        GameMap m=fixture(); m.setOwner(p(3,3),Owner.ORANGE);
        var changes=rules.capture(m,Owner.BLUE,loop());
        check(changes.size()==6,"Loop claims five trail cells and interior");
        check(m.ownerAt(p(3,3))==Owner.BLUE,"Enemy land captured");
        check(m.ownerAt(p(0,0))==Owner.NONE,"Exterior preserved");

        m=fixture(); m.setCore(p(3,3),Owner.ORANGE);
        rules.capture(m,Owner.BLUE,loop());
        check(m.ownerAt(p(3,3))==Owner.ORANGE,"Enemy core preserved");

        m=fixture(); m.setObstacle(p(3,3)); rules.capture(m,Owner.BLUE,loop());
        check(!m.passable(p(3,3)),"Obstacle preserved");

        m=fixture(); int original=m.count(Owner.BLUE);
        try { rules.capture(m,Owner.BLUE,List.of(p(2,2),p(4,2),p(2,4)));
            throw new AssertionError("Invalid path accepted");
        } catch (IllegalArgumentException expected) { }
        check(m.count(Owner.BLUE)==original,"Rejected operation is atomic");

        m=fixture();
        // Pre-existing isolated hole must not be claimed by an unrelated new loop.
        for (Position q:List.of(p(6,5),p(5,6),p(7,6),p(6,7))) m.setOwner(q,Owner.BLUE);
        rules.capture(m,Owner.BLUE,loop());
        check(m.ownerAt(p(6,6))==Owner.NONE,"Old holes preserved");

        m=new GameMap(5,5);
        for(Position q:m.cells()) m.setOwner(q,Owner.BLUE);
        m.setCore(p(2,2),Owner.BLUE);
        var removed=rules.erode(m,Owner.BLUE);
        check(removed.size()==3,"25 cells lose ceil(10%) = 3");
        check(removed.stream().allMatch(c -> c.position().x()==0 || c.position().x()==4
            || c.position().y()==0 || c.position().y()==4),"Only edge removed first");
        check(m.ownerAt(p(2,2))==Owner.BLUE,"Core preserved");

        m=new GameMap(3,3); for(Position q:m.cells()) m.setCore(q,Owner.BLUE);
        check(rules.erode(m,Owner.BLUE).isEmpty(),"All-core map terminates");
        m=new GameMap(7,7); m.setOwner(p(1,1),Owner.BLUE);m.setOwner(p(5,5),Owner.BLUE);
        check(rules.erode(m,Owner.BLUE).size()==1,"Disconnected islands supported");
        check(rules.erode(new GameMap(3,3),Owner.BLUE).isEmpty(),"Empty land supported");

        m=new GameMap(6,6);
        for(int y=0;y<=2;y++) m.setOwner(p(1,y),Owner.BLUE);
        rules.capture(m,Owner.BLUE,List.of(p(1,0),p(2,0),p(3,0),p(3,1),p(3,2),p(2,2),p(1,2)));
        check(m.ownerAt(p(2,1))==Owner.BLUE,"Closed loop touching map edge fills interior");
        check(m.ownerAt(p(5,5))==Owner.NONE,"Edge closure preserves exterior");

        m=fixture();
        rules.capture(m,Owner.BLUE,List.of(p(2,2),p(3,2),p(3,1),p(2,1),p(2,2)));
        check(m.ownerAt(p(3,1))==Owner.BLUE,"Trail may return to departure cell");
        System.out.println("PASS: " + checks + " core checks");
    }
}
