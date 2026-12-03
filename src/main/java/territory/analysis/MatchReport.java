package territory.analysis;

import territory.account.MatchResult.Stats;

public record MatchReport(String id,String endedAt,String blueName,String orangeName,String mode,String outcome,
                          String reason,double duration,int ownSeat,Stats blue,Stats orange,BattleAnalysis analysis,territory.core.MapDefinition map){
 public MatchReport(String id,String endedAt,String blueName,String orangeName,String mode,String outcome,String reason,double duration,int ownSeat,Stats blue,Stats orange,BattleAnalysis analysis){this(id,endedAt,blueName,orangeName,mode,outcome,reason,duration,ownSeat,blue,orange,analysis,null);}
}
