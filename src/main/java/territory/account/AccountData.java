package territory.account;

import java.util.List;

/** Public account DTOs contain no password hash or session token. */
public final class AccountData {
    private AccountData(){}
    public record User(long id,String username){}
    public record Profile(String username,int rating,String rank,int matches,int wins,int draws,
                          int kills,int casts,String title,List<String> achievements,long coins,long totalExp){
        public Profile(String username,int rating,String rank,int matches,int wins,int draws,int kills,int casts,String title,List<String> achievements){this(username,rating,rank,matches,wins,draws,kills,casts,title,achievements,0,0);}
        public int level(){return ProgressionService.level(totalExp);}
        public long levelExp(){return ProgressionService.current(totalExp);}
        public long nextExp(){return ProgressionService.needed(totalExp);}
    }
    public record Reward(long coins,long exp,int beforeLevel,int afterLevel,String code){
        public Reward{if(coins<0||exp<0||beforeLevel<1||afterLevel<beforeLevel)throw new IllegalArgumentException("Invalid reward");}
        public static Reward legacy(){return new Reward(0,0,1,1,"LEGACY");}
    }
    public record Leader(int position,String username,int rating,String rank,int matches,int wins,String title){}
    public record History(String id,String endedAt,String opponent,String mode,String result,int area,int enemyArea,
                          int kills,int deaths,int casts,int ratingDelta,String reason,Reward reward){
        public History(String id,String endedAt,String opponent,String mode,String result,int area,int enemyArea,int kills,int deaths,int casts,int ratingDelta,String reason){this(id,endedAt,opponent,mode,result,area,enemyArea,kills,deaths,casts,ratingDelta,reason,Reward.legacy());}
    }
    public record ShopState(List<ShopCatalog.Item> catalog,List<String> owned,String equipped){public ShopState{catalog=List.copyOf(catalog);owned=List.copyOf(owned);}public static ShopState defaults(){return new ShopState(ShopCatalog.ITEMS,ShopCatalog.ITEMS.stream().filter(i->i.price()==0).map(ShopCatalog.Item::id).toList(),ShopCatalog.defaults());}}
    public record Dashboard(Profile profile,List<History> history,List<Leader> leaderboard,ShopState shop){public Dashboard(Profile profile,List<History> history,List<Leader> leaderboard){this(profile,history,leaderboard,ShopState.defaults());}}

}
