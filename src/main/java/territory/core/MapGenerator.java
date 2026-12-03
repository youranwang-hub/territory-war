package territory.core;
import java.util.*;
/** Versioned deterministic generator. Enumeration order is part of version mirror-1. */
public final class MapGenerator {
 public static final int TARGET_BLOCKED=192,MAX_ATTEMPTS=32;
 public static final String VERSION="mirror-1";
 private MapGenerator(){}
 public static MapDefinition generate(long seed){return generate(seed,MAX_ATTEMPTS);}
 public static MapDefinition generate(long seed,int retries){if(retries<0||retries>MAX_ATTEMPTS)throw new IllegalArgumentException("Retry bound");Random random=new Random(seed);for(int attempt=1;attempt<=retries;attempt++){var blocks=new LinkedHashSet<Position>();int budget=0;while(blocks.size()<TARGET_BLOCKED&&budget++<2000){int x=2+2*random.nextInt(13),y=2+2*random.nextInt(18);boolean safe=false;for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++)if(Math.abs(x+dx-5)<=4&&Math.abs(y+dy-20)<=4)safe=true;if(safe)continue;for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++){blocks.add(new Position(x+dx,y+dy));blocks.add(new Position(59-x-dx,y+dy));}}
 var nodes=new ArrayList<EnergyManager.Node>();for(int yield=1;yield<=2;yield++){for(int k=0;k<2000;k++){Position p=new Position(10+random.nextInt(19),4+random.nextInt(32));if(blocks.contains(p)||nodes.stream().anyMatch(n->n.position().equals(p)))continue;nodes.add(new EnergyManager.Node(p,yield));nodes.add(new EnergyManager.Node(new Position(59-p.x(),p.y()),yield));break;}}
 var definition=new MapDefinition(seed,VERSION,attempt,new ArrayList<>(blocks),nodes);if(MapValidator.valid(definition))return definition;}
 var fixed=MapDefinition.fixed();return new MapDefinition(seed,"fixed-fallback-1",retries,fixed.obstacles(),fixed.nodes());}
}
