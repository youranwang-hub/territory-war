package territory.core;

import java.util.*;

/** Local two-human simulation. Swing and future server code drive this same engine. */
public final class GameEngine {
    private final GameMap map = new GameMap(60,40);
    private final Player blue = new Player(Owner.BLUE,new Position(5,20),Direction.RIGHT);
    private final Player orange = new Player(Owner.ORANGE,new Position(54,20),Direction.LEFT);
    private final TerritoryManager territories = new TerritoryManager();
    private final EnergyManager energy;
    private double elapsed, accumulator;
    private boolean finished;
    private String message="离开领地画出轨迹，再返回己方领地完成圈地";
    private boolean loadoutsLocked;
    private final List<GameObserver> observers=new ArrayList<>();
    private double simulationTime,nextSample=1;
    private boolean announcedStart;
    private final Map<Position,Owner> nodeOwners=new HashMap<>();
    private final MapDefinition definition;
    public MapDefinition definition(){return definition;}
    public GameEngine() {this(new Random());}
    public GameEngine(Random random) {this(random,MapDefinition.fixed());}
    public GameEngine(Random random,MapDefinition definition) {
        this.definition=Objects.requireNonNull(definition);energy=new EnergyManager(random,definition.nodes());
        initialize(blue);initialize(orange);for(Position p:definition.obstacles())map.setObstacle(p);
    }
    private void initialize(Player p) {
        for(int y=p.position().y()-2;y<=p.position().y()+2;y++)
            for(int x=p.position().x()-2;x<=p.position().x()+2;x++) {
                Position q=new Position(x,y); map.setOwner(q,p.owner());
                if(Math.abs(x-p.position().x())<=1 && Math.abs(y-p.position().y())<=1)
                    map.setCore(q,p.owner());
            }
    }
    public GameMap map() { return map; }
    public EnergyManager energy(){return energy;}
    public void addObserver(GameObserver observer){
        observers.add(Objects.requireNonNull(observer));observer.onSample(simulationTime,map.count(Owner.BLUE),map.count(Owner.ORANGE));
        observer.onMove(Owner.BLUE,blue.position());observer.onMove(Owner.ORANGE,orange.position());
    }
    private void event(Owner actor,String type,String detail){for(GameObserver observer:observers)observer.onEvent(simulationTime,actor,type,detail);}
    private void sample(){for(GameObserver observer:observers)observer.onSample(simulationTime,map.count(Owner.BLUE),map.count(Owner.ORANGE));}
    public boolean equip(Owner owner,SkillType first,SkillType second){
        if(loadoutsLocked||elapsed>0||finished)return false;
        player(owner).equip(first,second);return true;
    }
    public void lockLoadouts(){loadoutsLocked=true;}
    private Player player(Owner owner){
        if(owner==Owner.BLUE)return blue;if(owner==Owner.ORANGE)return orange;
        throw new IllegalArgumentException("Invalid player");
    }
    public boolean boost(Owner owner){return !finished&&loadoutsLocked&&player(owner).boost();} public boolean cast(Owner owner,int slot){
        Player p=player(owner),enemy=p==blue?orange:blue;
        if(slot<0||slot>1)throw new IllegalArgumentException("Invalid skill slot");
        if(finished||!loadoutsLocked){p.feedback("对局尚未开始或已结束");return false;}
        SkillType skill=p.skill(slot);
        if(p.cooldown(slot)>0){p.feedback(skill+"冷却中");return false;}
        if(p.energy()+1e-9<skill.cost()){p.feedback("能源不足，需要 "+(int)skill.cost());return false;}
        double radius=SkillConfig.value("frost.radius",8);
        if(skill==SkillType.FROST && Math.hypot(p.position().x()-enemy.position().x(),p.position().y()-enemy.position().y())>radius){
            p.feedback("敌方不在寒霜范围内（"+(int)radius+"格）");return false;
        }
        Position before=p.position();p.spend(slot);skill.apply(p,enemy);p.recordCast();p.feedback("释放成功："+skill);
        if(!before.equals(p.position()))for(GameObserver observer:observers)observer.onMove(owner,p.position());
        event(owner,"SKILL",skill.toString());
        return true;
    }
    public Player blue() { return blue; }
    public Player orange() { return orange; }
    public String message() { return message; }
    public boolean finished() { return finished; }
    public double remaining() { return Math.max(0,180-elapsed); }
    public double share(Owner owner) {
        return (double)map.count(owner)/map.cells().stream().filter(map::passable).count();
    }
    public void update(double seconds) {
        if(!Double.isFinite(seconds) || seconds<0) throw new IllegalArgumentException("Invalid time");
        if(finished) return;
        // Small fixed slices allow independent speeds while preserving grid collision checks.
        double active=Math.min(seconds,180-elapsed);
        accumulator+=active; elapsed+=active;
        if(active>0)lockLoadouts();
        if(active>0&&!announcedStart){announcedStart=true;event(Owner.NONE,"START","对局开始");}
        while(accumulator+1e-9>=1.0/60 && !finished) {
            double dt=1.0/60;
            simulationTime+=dt;
            energy.update(map,blue,orange,dt);
            boolean moveBlue=blue.movementDue(dt),moveOrange=orange.movementDue(dt);
            blue.advanceClock(dt);orange.advanceClock(dt);
            if(moveBlue||moveOrange)step(moveBlue,moveOrange);
            if(simulationTime+1e-8>=nextSample){sample();nextSample+=1;}
            accumulator-=dt;
        }
        if(elapsed>=180 && !finished) finish();
    }
    private record Move(Position position, Direction direction) { }
    private Move propose(Player p) {
        Direction d=p.nextDirection();
        for(Direction option:List.of(d,d.clockwise(),d.counterclockwise(),d.opposite())) {
            Position next=option.move(p.position());
            if(map.passable(next) && (map.coreAt(next)==Owner.NONE || map.coreAt(next)==p.owner()))
                return new Move(next,option);
        }
        return new Move(p.position(),p.direction());
    }
    private void step(boolean moveBlue,boolean moveOrange) {
        Move b=moveBlue?propose(blue):new Move(blue.position(),blue.direction());
        Move o=moveOrange?propose(orange):new Move(orange.position(),orange.direction());
        boolean deadB=selfHit(blue,b), deadO=selfHit(orange,o);
        // Both players are evaluated against the same pre-move trail snapshot.
        boolean cutB=cuts(orange,o,blue)&&!blue.consumeTrailShield();
        boolean cutO=cuts(blue,b,orange)&&!orange.consumeTrailShield();
        if(cutB)deadB=true;if(cutO)deadO=true;
        boolean contact=b.position().equals(o.position()) ||
                (b.position().equals(orange.position()) && o.position().equals(blue.position()));
        if(contact) {
            boolean homeB=map.ownerAt(b.position())==Owner.BLUE;
            boolean homeO=map.ownerAt(o.position())==Owner.ORANGE;
            if(homeB==homeO) { deadB=true; deadO=true; }
            else if(homeB) deadO=true; else deadB=true;
        }
        if(blue.protectedNow()) deadB=false;
        if(orange.protectedNow()) deadO=false;
        if(deadB&&(cutB||(contact&&!deadO)))orange.recordKill();
        if(deadO&&(cutO||(contact&&!deadB)))blue.recordKill();
        Position oldB=blue.position(), oldO=orange.position();
        if(deadB) die(blue); else if(moveBlue) blue.move(b.position(),b.direction());
        if(deadO) die(orange); else if(moveOrange) orange.move(o.position(),o.direction());
        // Prototype convention: simultaneous closures resolve BLUE then ORANGE.
        if(!deadB) resolveTrail(blue,oldB);
        if(!deadO) resolveTrail(orange,oldO);
        if(!deadB&&energy.collect(blue))event(Owner.BLUE,"SUPPLY","拾取能源补给");
        if(!deadO&&energy.collect(orange))event(Owner.ORANGE,"SUPPLY","拾取能源补给");
        for(GameObserver observer:observers){
            if(!oldB.equals(blue.position()))observer.onMove(Owner.BLUE,blue.position());
            if(!oldO.equals(orange.position()))observer.onMove(Owner.ORANGE,orange.position());
        }
        for(int i=0;i<energy.nodes().size();i++){
            Owner current=map.ownerAt(energy.nodes().get(i).position());
            Position nodePosition=energy.nodes().get(i).position();if(current!=nodeOwners.getOrDefault(nodePosition,Owner.NONE)){event(current,"NODE","能源节点 "+(i+1)+" 归属变更");nodeOwners.put(nodePosition,current);}
        }
        if(share(Owner.BLUE)>=0.70 || share(Owner.ORANGE)>=0.70) finish();
    }
    private boolean cuts(Player attacker,Move move,Player victim){
        return !attacker.position().equals(move.position())&&!attacker.protectedNow()&&!victim.protectedNow()
            &&victim.trailContains(move.position());
    }
    private boolean selfHit(Player p,Move m) {
        return !p.position().equals(m.position()) && p.trailContains(m.position())
                && map.ownerAt(m.position())!=p.owner();
    }
    private void die(Player p) {
        int lost=territories.erode(map,p.owner()).size(); p.respawn();
        message=(p.owner()==Owner.BLUE ? "蓝方" : "橙方")+"重生 · 边缘腐蚀 "+lost+" 格 · 保护 2 秒";
        event(p.owner(),"DEATH","死亡重生，腐蚀 "+lost+" 格");
    }
    private void resolveTrail(Player p,Position old) {
        if(old.equals(p.position())) return;
        if(map.ownerAt(p.position())!=p.owner()) {
            if(p.trail().isEmpty()) p.startTrail(old);
            // Self-intersections during protection cancel the trail rather than create invalid polygons.
            if(p.trailContains(p.position())) { p.clearTrail(); return; }
            p.appendTrail(p.position());
        } else if(!p.trail().isEmpty()) {
            // Opponent capture may have changed a departure cell or intermediate cells.
            List<Position> path=new ArrayList<>(p.trail()); path.add(p.position());
            if(map.ownerAt(path.get(0))==p.owner()) {
                int lastHome=0;
                for(int i=1;i<path.size()-1;i++) if(map.ownerAt(path.get(i))==p.owner()) lastHome=i;
                List<Position> suffix=path.subList(lastHome,path.size());
                if(suffix.size()>=3) {
                    int gained=territories.capture(map,p.owner(),suffix).size();
                    if(gained>0)p.recordCapture();
                    if(gained>0)event(p.owner(),"CAPTURE","圈地新增 "+gained+" 格");
                    message=(p.owner()==Owner.BLUE ? "蓝方" : "橙方")+"圈地成功 · 新增 "+gained+" 格";
                }
            }
            p.clearTrail();
        }
    }
    private void finish() {
        finished=true;
        int b=map.count(Owner.BLUE),o=map.count(Owner.ORANGE);
        message=b==o ? "对局结束 · 平局" : "对局结束 · "+(b>o ? "蓝方" : "橙方")+"获胜";
        event(Owner.NONE,"END",message);sample();
    }
}
