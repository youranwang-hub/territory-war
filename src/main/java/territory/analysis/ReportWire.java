package territory.analysis;

import territory.account.MatchResult.Stats;
import java.io.*;

public final class ReportWire {
    private ReportWire(){}
    public static void write(DataOutputStream out,MatchReport r)throws IOException{
        out.writeUTF(r.id());out.writeUTF(r.endedAt());out.writeUTF(r.blueName());out.writeUTF(r.orangeName());out.writeUTF(r.mode());out.writeUTF(r.outcome());out.writeUTF(r.reason());out.writeDouble(r.duration());out.writeInt(r.ownSeat());
        stats(out,r.blue());stats(out,r.orange());AnalysisWire.write(out,r.analysis());out.writeUTF(r.map()==null?"":r.map().encode());
    }
    private static void stats(DataOutputStream out,Stats s)throws IOException{out.writeInt(s.area());out.writeInt(s.deaths());out.writeInt(s.kills());out.writeInt(s.captures());out.writeInt(s.casts());}
    private static Stats stats(DataInputStream in)throws IOException{
        try{return new Stats(in.readInt(),in.readInt(),in.readInt(),in.readInt(),in.readInt());}catch(IllegalArgumentException e){throw new IOException("Invalid report stats",e);}
    }
    public static MatchReport read(DataInputStream in)throws IOException{
        String id=in.readUTF(),ended=in.readUTF(),blue=in.readUTF(),orange=in.readUTF(),mode=in.readUTF(),outcome=in.readUTF(),reason=in.readUTF();
        double duration=in.readDouble();int seat=in.readInt();if(!Double.isFinite(duration)||duration<0||duration>181||seat<0||seat>1)throw new IOException("Invalid report");
        var bs=stats(in);var os=stats(in);var analysis=AnalysisWire.read(in);String layout=in.readUTF();return new MatchReport(id,ended,blue,orange,mode,outcome,reason,duration,seat,bs,os,analysis,layout.isEmpty()?null:territory.core.MapDefinition.decode(layout));
    }
}
