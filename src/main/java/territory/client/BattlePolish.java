package territory.client;

import territory.net.Snapshot;
import territory.core.Position;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

/** EDT-confined snapshot presentation; never writes simulation state. */
final class BattlePolish {
    static final class Motion {
        double x,y,angle,fromX,fromY,fromAngle; long start;
        double fraction(long now){return Math.min(1,Math.max(0,(now-start)/45_000_000.0));}
        double x(long now){return fromX+(x-fromX)*fraction(now);}
        double y(long now){return fromY+(y-fromY)*fraction(now);}
        double angle(long now){return fromAngle+Math.atan2(Math.sin(angle-fromAngle),Math.cos(angle-fromAngle))*fraction(now);}
        void accept(Snapshot.Pawn p,long now,boolean reset){
            double px=x(now),py=y(now),pa=angle(now);
            reset|=Math.abs(p.x()-x)+Math.abs(p.y()-y)>2;
            x=p.x();y=p.y();angle=p.direction()*Math.PI/2;
            fromX=reset?x:px;fromY=reset?y:py;fromAngle=reset?angle:pa;start=now;
        }
    }
    record Flash(double x,double y,int owner,long start,int kind,double delay,String text){}
    final Motion[] motion={new Motion(),new Motion()};
    final ArrayDeque<Flash> flashes=new ArrayDeque<>();
    private Snapshot previous;
    private long updated;
    private final double[] energy=new double[2],fromEnergy=new double[2],area=new double[2],fromArea=new double[2];
    void clear(){previous=null;flashes.clear();}
    int effects(){return flashes.size();}
    double value(int owner,boolean land,long now){double t=Math.min(1,Math.max(0,(now-updated)/120_000_000.0));double[] a=land?area:energy,b=land?fromArea:fromEnergy;return b[owner]+(a[owner]-b[owner])*t;}
    void accept(Snapshot s,long now){
        Snapshot old=previous;
        boolean reset=old==null||!old.room().equals(s.room())||!old.status().equals(s.status())||s.remaining()>old.remaining()+.1;
        if(reset)flashes.clear();
        if(!reset){for(var node:old.nodes())if(s.nodes().stream().noneMatch(v->v.x()==node.x()&&v.y()==node.y()))add(new Flash(node.x(),node.y(),1,now,6,0,""));for(Position supply:old.supplies())if(!s.supplies().contains(supply))add(new Flash(supply.x(),supply.y(),1,now,6,0,""));}
        for(int n=0;n<2;n++){
            var p=n==0?s.blue():s.orange();var q=old==null?p:n==0?old.blue():old.orange();
            motion[n].accept(p,now,reset||p.deaths()!=q.deaths());
            fromEnergy[n]=reset?p.energy():value(n,false,now);fromArea[n]=reset?0:value(n,true,now);
            energy[n]=p.energy();int count=0,gain=0;
            for(int i=0;i<s.cells().size();i++){
                int owner=s.cells().get(i).owner();if(owner==n+1)count++;
                if(!reset&&owner!=old.cells().get(i).owner()){
                    if(owner==n+1){gain++;double distance=Math.abs(i%60-p.x())+Math.abs(i/60-p.y());add(new Flash(i%60,i/60,n+1,now,0,Math.min(.3,distance*.008),""));}
                    else if(old.cells().get(i).owner()==n+1&&owner==0)add(new Flash(i%60,i/60,n+1,now,1,0,""));
                }
            }
            area[n]=count;if(reset)fromArea[n]=count;
            if(!reset){
                if(gain>3)add(new Flash(p.x(),p.y(),n+1,now,3,0,"+"+gain+" 领地"));
                if(p.deaths()>q.deaths()){
                    add(new Flash(q.x(),q.y(),n+1,now,4,0,""));
                    add(new Flash(p.x(),p.y(),n+1,now,2,0,""));
                    for(Position t:q.trail())add(new Flash(t.x(),t.y(),n+1,now,1,0,""));
                }
                if(q.trailShield()>0&&p.trailShield()<=0)add(new Flash(p.x(),p.y(),n+1,now,4,0,""));
                for(int k=0;k<Math.min(p.abilities().size(),q.abilities().size());k++)if(p.abilities().get(k).type()==territory.core.SkillType.RETREAT.ordinal()&&p.abilities().get(k).cooldown()>q.abilities().get(k).cooldown()+.5)add(new Flash(q.x(),q.y(),n+1,now,7,0,""));
                if(p.slow()>q.slow()+.5)add(new Flash(p.x(),p.y(),n+1,now,5,0,""));
                if(p.overload()>q.overload()+.5)add(new Flash(p.x(),p.y(),n+1,now,6,0,""));
                if(Math.abs(p.x()-q.x())+Math.abs(p.y()-q.y())>2)add(new Flash(p.x(),p.y(),n+1,now,2,0,""));
            }
        }
        updated=now;previous=s;
    }
    private void add(Flash f){if(flashes.size()>=6000)flashes.removeFirst();flashes.add(f);}
    void paint(Graphics2D g,long now){
        flashes.removeIf(f->(now-f.start())/1e9>1.1+f.delay());
        boolean rippleBlue=previous!=null&&territory.account.ShopCatalog.slot(previous.blueStyle(),2).equals("capture_ripple"),rippleOrange=previous!=null&&territory.account.ShopCatalog.slot(previous.orangeStyle(),2).equals("capture_ripple"),shardsBlue=previous!=null&&territory.account.ShopCatalog.slot(previous.blueStyle(),3).equals("kill_shards"),shardsOrange=previous!=null&&territory.account.ShopCatalog.slot(previous.orangeStyle(),3).equals("kill_shards");
        for(Flash f:flashes){double t=(now-f.start())/1e9-f.delay();if(t<0)continue;double fade=Math.max(0,1-t/.85);if(fade<=0)continue;
            Color c=f.owner()==1?UiTheme.BLUE:UiTheme.ORANGE;g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),(int)(130*fade)));g.setStroke(new BasicStroke(.09f));
            double x=f.x()+.5,y=f.y()+.5;
            switch(f.kind()){
                case 0->{g.fill(new Rectangle2D.Double(f.x(),f.y(),1,1));if((f.owner()==1?rippleBlue:rippleOrange)&&((int)f.x()%4==0)&&((int)f.y()%4==0)){double r=.5+t;g.draw(new Ellipse2D.Double(x-r,y-r,2*r,2*r));}}
                case 1->g.draw(new Rectangle2D.Double(f.x()+t*.3,f.y()+t*.3,1-t*.6,1-t*.6));
                case 3->{g.setFont(UiTheme.font(Font.BOLD,1).deriveFont(.9f));g.drawString(f.text(),(float)x,(float)(y-t*2));}
                case 7->{double r=Math.max(.05,.8-t);g.draw(new Rectangle2D.Double(x-r,y-r,r*2,r*2));}
                case 5->{g.setColor(new Color(120,200,245,(int)(160*fade)));for(int k=0;k<6;k++){double a=k*Math.PI/3,px=x+Math.cos(a)*(1+t*2),py=y+Math.sin(a)*(1+t*2);Path2D ice=new Path2D.Double();ice.moveTo(px,py-.3);ice.lineTo(px+.2,py);ice.lineTo(px,py+.3);ice.lineTo(px-.2,py);ice.closePath();g.draw(ice);}}
                case 4->{for(int i=0;i<8;i++){double a=i*Math.PI/4;if((f.owner()==1?shardsBlue:shardsOrange)){double px=x+Math.cos(a)*t*3,py=y+Math.sin(a)*t*3;Path2D shard=new Path2D.Double();shard.moveTo(px,py-.22);shard.lineTo(px+.16,py+.16);shard.lineTo(px-.16,py+.16);shard.closePath();g.fill(shard);}else g.fill(new Rectangle2D.Double(x+Math.cos(a)*t*3,y+Math.sin(a)*t*3,.22,.22));}}
                default->{if(f.kind()==5)g.setColor(new Color(120,200,245,(int)(160*fade)));if(f.kind()==6)g.setColor(new Color(245,197,66,(int)(160*fade)));double r=.5+t*2;g.draw(new Ellipse2D.Double(x-r,y-r,r*2,r*2));}
            }
        }
    }
}
