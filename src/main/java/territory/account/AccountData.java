package territory.account;

import java.util.List;

/** Public account DTOs contain no password hash or session token. */
public final class AccountData {
    private AccountData(){}
    public record User(long id,String username){}
    public record Profile(String username,int rating,String rank,int matches,int wins,int draws,
                          int kills,int casts,String title,List<String> achievements){}
    public record Leader(int position,String username,int rating,String rank,int matches,int wins,String title){}
    public record History(String id,String endedAt,String opponent,String mode,String result,int area,int enemyArea,
                          int kills,int deaths,int casts,int ratingDelta,String reason){}
    public record Dashboard(Profile profile,List<History> history,List<Leader> leaderboard){}
}
