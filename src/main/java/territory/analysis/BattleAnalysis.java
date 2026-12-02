package territory.analysis;

import java.util.List;

public record BattleAnalysis(int width,int height,int playable,List<Sample> samples,
                             List<Integer> blueHeat,List<Integer> orangeHeat,List<Event> events) {
    public record Sample(double time,int blueArea,int orangeArea){}
    public record Event(double time,int actor,String type,String detail){}
    public BattleAnalysis {
        samples=List.copyOf(samples);blueHeat=List.copyOf(blueHeat);orangeHeat=List.copyOf(orangeHeat);events=List.copyOf(events);
        if(width<1||height<1||width*height>10000||playable<1||blueHeat.size()!=width*height||orangeHeat.size()!=width*height)
            throw new IllegalArgumentException("Invalid analysis grid");
    }
    public static BattleAnalysis empty(){return new BattleAnalysis(60,40,2384,List.of(),java.util.Collections.nCopies(2400,0),java.util.Collections.nCopies(2400,0),List.of());}
}
