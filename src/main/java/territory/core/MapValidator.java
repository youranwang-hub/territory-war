package territory.core;
import java.util.*;
public final class MapValidator {
 private MapValidator(){}
 public static boolean valid(MapDefinition d){Set<Position> blocked=new HashSet<>(d.obstacles());if(blocked.size()<144||blocked.size()>240||d.nodes().size()!=4)return false;
 for(Position p:blocked){if(!blocked.contains(new Position(59-p.x(),p.y())))return false;if((Math.abs(p.x()-5)<=4||Math.abs(p.x()-54)<=4)&&Math.abs(p.y()-20)<=4)return false;}
 boolean[] visited=new boolean[2400];var q=new ArrayDeque<Position>();q.add(new Position(5,20));visited[1205]=true;int count=0;while(!q.isEmpty()){var p=q.removeFirst();count++;int degree=0;for(var n:neighbors(p))if(pass(n,blocked)){degree++;int i=n.y()*60+n.x();if(!visited[i]){visited[i]=true;q.add(n);}}if(degree<2)return false;}if(count!=2400-blocked.size())return false;
 for(var n:d.nodes())if(!visited[n.position().y()*60+n.position().x()]||d.nodes().stream().noneMatch(other->other.yield()==n.yield()&&other.position().equals(new Position(59-n.position().x(),n.position().y()))))return false;
 // Autonomous wall-following can loop by design. Reject small traps, not all cycles.
 for(Position spawn:List.of(new Position(5,20),new Position(54,20)))for(int dir=0;dir<4;dir++){var states=new HashMap<Integer,Integer>();var cells=new ArrayList<Position>();Position p=spawn;int facing=dir;for(int i=0;i<9601;i++){int key=(p.y()*60+p.x())*4+facing;Integer previous=states.putIfAbsent(key,cells.size());if(previous!=null){if(new HashSet<>(cells.subList(previous,cells.size())).size()<12)return false;break;}cells.add(p);boolean moved=false;for(int turn:new int[]{0,1,3,2}){int next=(facing+turn)%4;Position n=neighbors(p).get(next);if(pass(n,blocked)){p=n;facing=next;moved=true;break;}}if(!moved)return false;}}
 return true;}
 private static List<Position> neighbors(Position p){return List.of(new Position(p.x(),p.y()-1),new Position(p.x()+1,p.y()),new Position(p.x(),p.y()+1),new Position(p.x()-1,p.y()));}
 private static boolean pass(Position p,Set<Position> blocked){return p.x()>=0&&p.x()<60&&p.y()>=0&&p.y()<40&&!blocked.contains(p);}
}
