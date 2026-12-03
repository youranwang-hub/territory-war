package territory.account;

import java.util.Objects;

/** Constructed only by the authoritative server, never accepted as a client command. */
public record MatchResult(String id,long blueId,long orangeId,boolean ranked,Outcome outcome,String reason,
                          String endedAt,double duration,int playable,Stats blue,Stats orange,EndCode endCode) {
    public enum EndCode { NORMAL, FORFEIT, VOID, UNKNOWN }
    public MatchResult(String id,long blueId,long orangeId,boolean ranked,Outcome outcome,String reason,String endedAt,double duration,int playable,Stats blue,Stats orange){this(id,blueId,orangeId,ranked,outcome,reason,endedAt,duration,playable,blue,orange,EndCode.UNKNOWN);}
    public enum Outcome { BLUE,ORANGE,DRAW,VOID }
    public record Stats(int area,int deaths,int kills,int captures,int casts){
        public Stats{if(area<0||deaths<0||kills<0||captures<0||casts<0)throw new IllegalArgumentException("Negative stats");}
    }
    public MatchResult{
        Objects.requireNonNull(endCode);Objects.requireNonNull(id);Objects.requireNonNull(outcome);Objects.requireNonNull(reason);Objects.requireNonNull(endedAt);
        Objects.requireNonNull(blue);Objects.requireNonNull(orange);
        if(blueId==orangeId||playable<1||blue.area()>playable||orange.area()>playable||!Double.isFinite(duration)||duration<0)
            throw new IllegalArgumentException("Invalid match result");
    }
}
