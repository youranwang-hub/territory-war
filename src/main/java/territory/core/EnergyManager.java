package territory.core;

import java.util.*;

public final class EnergyManager {
    public record Node(Position position,int yield) { }
    private final List<Node> nodes=new ArrayList<>(List.of(new Node(new Position(15,10),1),new Node(new Position(44,29),1),
        new Node(new Position(15,29),1),new Node(new Position(44,10),1),new Node(new Position(29,20),2)));
    private final Set<Position> supplies=new LinkedHashSet<>();
    private final Random random;
    private double spawnClock;
    private final double interval=SkillConfig.value("supply.interval",15);
    public EnergyManager(Random random){this(random,MapDefinition.fixed().nodes());}
    public EnergyManager(Random random,List<Node> layout){nodes.clear();nodes.addAll(layout);this.random=random;if(interval<=0)throw new IllegalArgumentException("Invalid supply interval");}
    public List<Node> nodes(){return List.copyOf(nodes);}
    public Set<Position> supplies(){return Collections.unmodifiableSet(new LinkedHashSet<>(supplies));}
    public double recovery(GameMap map,Player p){
        int raw=nodes.stream().filter(n->map.ownerAt(n.position())==p.owner()).mapToInt(Node::yield).sum();
        double income=Math.min(raw,2)+.5*Math.max(raw-2,0);
        return 1+income*(p.overloadRemaining()>0?2:1);
    }
    void update(GameMap map,Player blue,Player orange,double dt){
        blue.gainEnergy(recovery(map,blue)*dt);orange.gainEnergy(recovery(map,orange)*dt);
        spawnClock+=dt;
        while(spawnClock+1e-9>=interval){spawnClock=Math.max(0,spawnClock-interval);if(supplies.size()<2)spawn(map,blue,orange);}
    }
    boolean collect(Player p){boolean picked=supplies.remove(p.position());picked=nodes.removeIf(n->n.position().equals(p.position()))||picked;if(picked)p.gainEnergy(SkillConfig.value("supply.energy",15));return picked;}
    private Set<Position> reachable(GameMap map,Player player){
        Set<Position> visited=new HashSet<>();Deque<Position> queue=new ArrayDeque<>();
        visited.add(player.position());queue.add(player.position());
        while(!queue.isEmpty())for(Position n:map.neighbors(queue.removeFirst())) {
            if(map.passable(n)&&(map.coreAt(n)==Owner.NONE||map.coreAt(n)==player.owner())&&visited.add(n))queue.addLast(n);
        }
        return visited;
    }
    private void spawn(GameMap map,Player blue,Player orange){
        Set<Position> accessible=reachable(map,blue);accessible.retainAll(reachable(map,orange));
        List<Position> candidates=map.cells().stream().filter(accessible::contains)
            .filter(p->map.ownerAt(p)==Owner.NONE&&map.coreAt(p)==Owner.NONE&&!supplies.contains(p))
            .filter(p->!p.equals(blue.position())&&!p.equals(orange.position()))
            .filter(p->!blue.trailContains(p)&&!orange.trailContains(p))
            .filter(p->nodes.stream().noneMatch(n->n.position().equals(p))).toList();
        if(!candidates.isEmpty())supplies.add(candidates.get(random.nextInt(candidates.size())));
    }
}
