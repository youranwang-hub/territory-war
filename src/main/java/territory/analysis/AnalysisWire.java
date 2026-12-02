package territory.analysis;

import java.io.*;
import java.util.*;

/** Shared storage/wire codec with bounded arrays, counters, strings and event lists. */
public final class AnalysisWire {
    private AnalysisWire(){}
    public static byte[] encode(BattleAnalysis analysis)throws IOException{var bytes=new ByteArrayOutputStream();write(new DataOutputStream(bytes),analysis);return bytes.toByteArray();}
    public static BattleAnalysis decode(byte[] bytes)throws IOException{return read(new DataInputStream(new ByteArrayInputStream(bytes)));}
    public static void write(DataOutputStream out,BattleAnalysis a)throws IOException{
        out.writeInt(1);out.writeInt(a.width());out.writeInt(a.height());out.writeInt(a.playable());out.writeInt(a.samples().size());
        for(var s:a.samples()){out.writeDouble(s.time());out.writeInt(s.blueArea());out.writeInt(s.orangeArea());}
        for(int value:a.blueHeat())out.writeInt(value);for(int value:a.orangeHeat())out.writeInt(value);
        out.writeInt(a.events().size());for(var e:a.events()){out.writeDouble(e.time());out.writeInt(e.actor());out.writeUTF(e.type());out.writeUTF(e.detail());}
    }
    private static int integer(DataInputStream in,int min,int max)throws IOException{int value=in.readInt();if(value<min||value>max)throw new IOException("Invalid analysis field");return value;}
    private static double time(DataInputStream in)throws IOException{double value=in.readDouble();if(!Double.isFinite(value)||value<0||value>181)throw new IOException("Invalid event time");return value;}
    public static BattleAnalysis read(DataInputStream in)throws IOException{
        if(in.readInt()!=1)throw new IOException("Unsupported analysis version");
        int w=integer(in,1,100),h=integer(in,1,100),playable=integer(in,1,w*h),count=integer(in,0,182);
        var samples=new ArrayList<BattleAnalysis.Sample>();double previous=-1;
        for(int i=0;i<count;i++){double t=time(in);if(t<previous)throw new IOException("Samples out of order");previous=t;samples.add(new BattleAnalysis.Sample(t,integer(in,0,w*h),integer(in,0,w*h)));}
        var blue=new ArrayList<Integer>();var orange=new ArrayList<Integer>();
        for(int i=0;i<w*h;i++)blue.add(integer(in,0,100000));for(int i=0;i<w*h;i++)orange.add(integer(in,0,100000));
        var events=new ArrayList<BattleAnalysis.Event>();count=integer(in,0,4000);
        for(int i=0;i<count;i++){double t=time(in);int actor=integer(in,0,2);String type=in.readUTF(),detail=in.readUTF();if(type.length()>40||detail.length()>300)throw new IOException("Event text too long");events.add(new BattleAnalysis.Event(t,actor,type,detail));}
        return new BattleAnalysis(w,h,playable,samples,blue,orange,events);
    }
}
