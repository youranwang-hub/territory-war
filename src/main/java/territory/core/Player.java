package territory.core;

import java.util.*;

public final class Player {
    private final Owner owner;
    private final Position spawn;
    private Position position;
    private Direction direction, requested;
    private final List<Position> trail = new ArrayList<>();
    private double protection,boostCooldown;
    private int deaths;
    private int kills,captures,casts;
    private double energy=20,movement;
    private final SkillType[] loadout={SkillType.HASTE,SkillType.SHIELD};
    private final double[] cooldowns=new double[2];
    double haste,trailShield,slow,overload;
    private String feedback="";
    public Player(Owner owner, Position spawn, Direction direction) {
        this.owner=owner; this.spawn=spawn; position=spawn;
        this.direction=direction; requested=direction;
    }
    public Owner owner() { return owner; }
    public Position position() { return position; }
    public Direction direction() { return direction; }
    public List<Position> trail() { return List.copyOf(trail); }
    public int deaths() { return deaths; }
    public int kills(){return kills;}
    public int captures(){return captures;}
    public int casts(){return casts;}
    void recordKill(){kills++;}
    void recordCapture(){captures++;}
    void recordCast(){casts++;}
    public boolean protectedNow() { return protection>0; }
    public double energy(){return energy;}
    public SkillType skill(int slot){return loadout[slot];}
    public double cooldown(int slot){return cooldowns[slot];}
    public double hasteRemaining(){return haste;} public double boostCooldown(){return boostCooldown;} boolean boost(){if(boostCooldown>0)return false;haste=3;boostCooldown=8;return true;}
    public double shieldRemaining(){return trailShield;}
    public double slowRemaining(){return slow;}
    public double overloadRemaining(){return overload;}
    public String feedback(){return feedback;}
    public double speed(){return 6*(haste>0?1.5:1)*(slow>0?0.6:1);}
    void feedback(String text){feedback=text;}
    void equip(SkillType first,SkillType second){
        Objects.requireNonNull(first);Objects.requireNonNull(second);
        if(first==second)throw new IllegalArgumentException("Choose two distinct skills");
        loadout[0]=first;loadout[1]=second;
    }
    void gainEnergy(double amount){energy=Math.min(100,energy+amount);}
    void spend(int slot){energy=Math.max(0,energy-loadout[slot].cost());cooldowns[slot]=loadout[slot].cooldown();}
    boolean consumeTrailShield(){if(trailShield<=0)return false;trailShield=0;return true;}
    boolean movementDue(double dt){movement+=speed()*dt;if(movement+1e-9<1)return false;movement-=1;return true;}
    public void request(Direction next) { requested=Objects.requireNonNull(next); }
    void advanceClock(double seconds) {
        boostCooldown=decrease(boostCooldown,seconds);protection=decrease(protection,seconds);haste=decrease(haste,seconds);
        trailShield=decrease(trailShield,seconds);slow=decrease(slow,seconds);overload=decrease(overload,seconds);
        for(int i=0;i<2;i++)cooldowns[i]=decrease(cooldowns[i],seconds);
    }
    private double decrease(double value,double seconds){return value-seconds<1e-9?0:value-seconds;}
    Direction nextDirection() { return requested==direction.opposite() ? direction : requested; }
    void move(Position next, Direction facing) {
        position=next; direction=facing; requested=facing;
    }
    void startTrail(Position departure) { trail.add(departure); }
    void appendTrail(Position p) { trail.add(p); }
    void clearTrail() { trail.clear(); }
    boolean trailContains(Position p) { return trail.contains(p); }
    void respawn() {
        retreat();protection=2;deaths++;haste=0;trailShield=0;slow=0;overload=0;
    }
    void retreat(){
        position=spawn;direction=owner==Owner.BLUE?Direction.RIGHT:Direction.LEFT;
        requested=direction;trail.clear();movement=0;
    }
}
