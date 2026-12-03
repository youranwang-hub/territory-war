package territory.net;

import territory.core.*;
import java.io.*;
import java.util.*;

/** Immutable wire/view model; no executable objects are deserialized. */
public record Snapshot(String room, String status, String message, double remaining,
                       java.util.List<Cell> cells, java.util.List<Node> nodes, java.util.List<Position> supplies, Pawn blue, Pawn orange,
                       String blueName,String orangeName,String matchId,boolean ranked,String outcome,int countdown,String blueRank,int blueRating,String orangeRank,int orangeRating,int rematchMask,int onlineMask,String mapData,String blueStyle,String orangeStyle) {
    public Snapshot(String room,String status,String message,double remaining,java.util.List<Cell> cells,java.util.List<Node> nodes,java.util.List<Position> supplies,Pawn blue,Pawn orange,String blueName,String orangeName){this(room,status,message,remaining,cells,nodes,supplies,blue,orange,blueName,orangeName,"",false,"",0,"",0,"",0,0,3,"",territory.account.ShopCatalog.defaults(),territory.account.ShopCatalog.defaults());}
    public Snapshot lifecycle(String id,boolean ranked,String outcome,int countdown,String br,int be,String or,int oe){return new Snapshot(room,status,message,remaining,cells,nodes,supplies,blue,orange,blueName,orangeName,id,ranked,outcome,countdown,br,be,or,oe,rematchMask,onlineMask,mapData,blueStyle,orangeStyle);}
    public Snapshot readiness(int ready,int online){return new Snapshot(room,status,message,remaining,cells,nodes,supplies,blue,orange,blueName,orangeName,matchId,ranked,outcome,countdown,blueRank,blueRating,orangeRank,orangeRating,ready,online,mapData,blueStyle,orangeStyle);}
    public Snapshot terrain(String data){return new Snapshot(room,status,message,remaining,cells,nodes,supplies,blue,orange,blueName,orangeName,matchId,ranked,outcome,countdown,blueRank,blueRating,orangeRank,orangeRating,rematchMask,onlineMask,data,blueStyle,orangeStyle);}
    public Snapshot cosmetics(String blue,String orange){return new Snapshot(room,status,message,remaining,cells,nodes,supplies,this.blue,this.orange,blueName,orangeName,matchId,ranked,outcome,countdown,blueRank,blueRating,orangeRank,orangeRating,rematchMask,onlineMask,mapData,blue,orange);}
    public record Cell(int owner,int core,boolean obstacle) { }
    public record Node(int x,int y,int yield) { }
    public record Ability(int type,double cost,double cooldown) { }
    public record Pawn(int x,int y,int direction,int deaths,boolean shield,java.util.List<Position> trail,
                       double energy,double recovery,double haste,double slow,double trailShield,double overload,
                       java.util.List<Ability> abilities,String feedback,double boostCooldown) { }
    private static Pawn pawn(Player p,GameEngine game,boolean reveal) {
        var abilities=new ArrayList<Ability>();
        if(reveal)for(int i=0;i<2;i++)abilities.add(new Ability(p.skill(i).ordinal(),p.skill(i).cost(),p.cooldown(i)));
        return new Pawn(p.position().x(),p.position().y(),p.direction().ordinal(),p.deaths(),p.protectedNow(),p.trail(),
            p.energy(),game.energy().recovery(game.map(),p),p.hasteRemaining(),p.slowRemaining(),p.shieldRemaining(),p.overloadRemaining(),List.copyOf(abilities),p.feedback(),p.boostCooldown());
    }
    public static Snapshot from(String room,String status,String message,GameEngine game) {
        var cells=new ArrayList<Cell>();
        for(Position p:game.map().cells()) cells.add(new Cell(game.map().ownerAt(p).ordinal(),
            game.map().coreAt(p).ordinal(),!game.map().passable(p)));
        var nodes=game.energy().nodes().stream().map(n->new Node(n.position().x(),n.position().y(),n.yield())).toList();
        return new Snapshot(room,status,message,game.remaining(),List.copyOf(cells),nodes,List.copyOf(game.energy().supplies()),
            pawn(game.blue(),game,!status.equals("WAITING")),pawn(game.orange(),game,!status.equals("WAITING")),"蓝方","橙方").terrain(game.definition().encode());
    }
    public Snapshot namedPlayers(String blueName,String orangeName){return new Snapshot(room,status,message,remaining,cells,nodes,supplies,blue,orange,blueName,orangeName,matchId,ranked,outcome,countdown,blueRank,blueRating,orangeRank,orangeRating,rematchMask,onlineMask,mapData,blueStyle,orangeStyle);}
    public void write(DataOutputStream out) throws IOException {
        out.writeUTF(room);out.writeUTF(status);out.writeUTF(message);out.writeDouble(remaining);
        for(Cell c:cells) {out.writeByte(c.owner());out.writeByte(c.core());out.writeBoolean(c.obstacle());}
        out.writeInt(nodes.size());for(Node n:nodes){out.writeInt(n.x());out.writeInt(n.y());out.writeInt(n.yield());}
        out.writeInt(supplies.size());for(Position p:supplies){out.writeInt(p.x());out.writeInt(p.y());}
        writePawn(out,blue);writePawn(out,orange);out.writeUTF(blueName);out.writeUTF(orangeName);out.writeUTF(matchId);out.writeBoolean(ranked);out.writeUTF(outcome);out.writeInt(countdown);out.writeUTF(blueRank);out.writeInt(blueRating);out.writeUTF(orangeRank);out.writeInt(orangeRating);out.writeInt(rematchMask);out.writeInt(onlineMask);out.writeUTF(mapData);out.writeUTF(blueStyle);out.writeUTF(orangeStyle);out.flush();
    }
    private static void writePawn(DataOutputStream out,Pawn p) throws IOException {
        out.writeInt(p.x());out.writeInt(p.y());out.writeByte(p.direction());out.writeInt(p.deaths());out.writeBoolean(p.shield());
        out.writeInt(p.trail().size());for(Position q:p.trail()){out.writeInt(q.x());out.writeInt(q.y());}
        out.writeDouble(p.energy());out.writeDouble(p.recovery());out.writeDouble(p.haste());out.writeDouble(p.slow());out.writeDouble(p.trailShield());out.writeDouble(p.overload());
        out.writeInt(p.abilities().size());for(Ability a:p.abilities()){out.writeInt(a.type());out.writeDouble(a.cost());out.writeDouble(a.cooldown());}
        out.writeUTF(p.feedback());out.writeDouble(p.boostCooldown());
    }
    public static Snapshot read(DataInputStream in) throws IOException {
        String room=in.readUTF(),status=in.readUTF(),message=in.readUTF();double remaining=in.readDouble();
        var cells=new ArrayList<Cell>(2400);
        for(int i=0;i<2400;i++) {
            int owner=in.readUnsignedByte(),core=in.readUnsignedByte();boolean obstacle=in.readBoolean();
            if(owner>2 || core>2) throw new IOException("Invalid cell");
            cells.add(new Cell(owner,core,obstacle));
        }
        int size=bounded(in.readInt(),0,16);var nodes=new ArrayList<Node>();
        for(int i=0;i<size;i++)nodes.add(new Node(bounded(in.readInt(),0,59),bounded(in.readInt(),0,39),bounded(in.readInt(),1,2)));
        size=bounded(in.readInt(),0,2);var supplies=new ArrayList<Position>();
        for(int i=0;i<size;i++)supplies.add(new Position(bounded(in.readInt(),0,59),bounded(in.readInt(),0,39)));
        return new Snapshot(room,status,message,remaining,List.copyOf(cells),List.copyOf(nodes),List.copyOf(supplies),readPawn(in),readPawn(in),in.readUTF(),in.readUTF(),in.readUTF(),in.readBoolean(),in.readUTF(),in.readInt(),in.readUTF(),in.readInt(),in.readUTF(),in.readInt(),in.readInt(),in.readInt(),in.readUTF(),in.readUTF(),in.readUTF());
    }
    private static Pawn readPawn(DataInputStream in) throws IOException {
        int x=in.readInt(),y=in.readInt(),direction=in.readUnsignedByte(),deaths=in.readInt();boolean shield=in.readBoolean();
        int size=in.readInt();if(size<0 || size>2401 || x<0 || x>=60 || y<0 || y>=40 || direction>3) throw new IOException("Invalid pawn");
        var trail=new ArrayList<Position>();
        for(int i=0;i<size;i++) {int a=in.readInt(),b=in.readInt();if(a<0||a>=60||b<0||b>=40)throw new IOException("Invalid trail");trail.add(new Position(a,b));}
        double energy=number(in,100),recovery=number(in,100),haste=number(in,3600),slow=number(in,3600),trailShield=number(in,3600),overload=number(in,3600);
        int count=bounded(in.readInt(),0,2);if(count==1)throw new IOException("Invalid loadout size");var abilities=new ArrayList<Ability>();
        for(int i=0;i<count;i++)abilities.add(new Ability(bounded(in.readInt(),0,SkillType.values().length-1),number(in,1000),number(in,3600)));
        return new Pawn(x,y,direction,deaths,shield,List.copyOf(trail),energy,recovery,haste,slow,trailShield,overload,List.copyOf(abilities),in.readUTF(),number(in,3600));
    }
    private static int bounded(int value,int min,int max)throws IOException {if(value<min||value>max)throw new IOException("Invalid field");return value;}
    private static double number(DataInputStream in,double max)throws IOException{double value=in.readDouble();if(!Double.isFinite(value)||value<0||value>max)throw new IOException("Invalid number");return value;}
}
