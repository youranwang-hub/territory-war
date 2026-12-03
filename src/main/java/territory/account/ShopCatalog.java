package territory.account;
import java.util.*;
/** Stable server catalog; free effect variants have no unapproved paid prices. */
public final class ShopCatalog {
 public record Item(String id,String category,String name,int price){}
 public static final List<String> CATEGORIES=List.of("SHIP","TRAIL","CAPTURE","KILL","VICTORY");
 public static final List<Item> ITEMS=List.of(new Item("ship_pioneer","SHIP","开拓者",0),new Item("ship_blade","SHIP","锋刃",300),new Item("ship_ghost","SHIP","幻影",500),new Item("ship_flame","SHIP","烈焰",600),new Item("ship_aurora","SHIP","极光",800),new Item("ship_lord","SHIP","星际领主",1200),new Item("trail_classic","TRAIL","经典轨迹",0),new Item("trail_dash","TRAIL","节奏轨迹",0),new Item("capture_classic","CAPTURE","经典填色",0),new Item("capture_ripple","CAPTURE","扩散环",0),new Item("kill_classic","KILL","经典碎片",0),new Item("kill_shards","KILL","星芒碎片",0),new Item("victory_classic","VICTORY","经典胜利",0),new Item("victory_grid","VICTORY","疆域旗帜",0));
 public static Item require(String id){return ITEMS.stream().filter(i->i.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("商品不存在"));}
 public static String defaults(){return "ship_pioneer,trail_classic,capture_classic,kill_classic,victory_classic";}
 public static String slot(String style,int n){String[] parts=style.split(",",-1);return parts.length==5?parts[n]:defaults().split(",")[n];}
 private ShopCatalog(){}
}
