package territory.analysis;

import territory.core.*;
import java.util.*;

public final class BattleCollector implements GameObserver {
    private final List<BattleAnalysis.Sample> samples=new ArrayList<>();
    private final List<BattleAnalysis.Event> events=new ArrayList<>();
    private final int[] blue=new int[2400],orange=new int[2400];
    @Override public void onEvent(double time,Owner actor,String type,String detail){
        if(events.size()<4000)events.add(new BattleAnalysis.Event(time,actor.ordinal(),type,detail));
    }
    @Override public void onMove(Owner actor,Position p){(actor==Owner.BLUE?blue:orange)[p.y()*60+p.x()]++;}
    @Override public void onSample(double time,int b,int o){
        BattleAnalysis.Sample sample=new BattleAnalysis.Sample(time,b,o);
        if(!samples.isEmpty()&&Math.abs(samples.get(samples.size()-1).time()-time)<1e-8)samples.set(samples.size()-1,sample);
        else if(samples.size()<182)samples.add(sample);
    }
    public BattleAnalysis snapshot(int playable){
        return new BattleAnalysis(60,40,playable,samples,Arrays.stream(blue).boxed().toList(),Arrays.stream(orange).boxed().toList(),events);
    }
}
