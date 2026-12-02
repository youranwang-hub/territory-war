package territory.core;

/** Enum strategies keep each skill's effect separate from cost/cooldown validation. */
public enum SkillType {
    HASTE("疾行",20,3,8) {
        @Override void apply(Player player,Player enemy){player.haste=duration();}
    },
    SHIELD("轨迹护盾",35,4,15) {
        @Override void apply(Player player,Player enemy){player.trailShield=duration();}
    },
    FROST("寒霜干扰",30,3,12) {
        @Override void apply(Player player,Player enemy){enemy.slow=duration();}
    },
    RETREAT("紧急撤离",40,0,20) {
        @Override void apply(Player player,Player enemy){player.retreat();}
    },
    OVERLOAD("能源超载",15,10,30) {
        @Override void apply(Player player,Player enemy){player.overload=duration();}
    };
    private final String label;
    private final double cost,duration,cooldown;
    SkillType(String label,double cost,double duration,double cooldown){
        this.label=label;
        this.cost=SkillConfig.value(name()+".cost",cost);
        this.duration=SkillConfig.value(name()+".duration",duration);
        this.cooldown=SkillConfig.value(name()+".cooldown",cooldown);
    }
    public double cost(){return cost;}
    public double duration(){return duration;}
    public double cooldown(){return cooldown;}
    abstract void apply(Player player,Player enemy);
    @Override public String toString(){return label;}
}
