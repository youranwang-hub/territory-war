package territory.account;

import territory.account.AccountData.*;
import java.sql.SQLException;
import java.util.List;
import territory.analysis.*;

public interface AccountRepository {
    default ShopState shop(long user)throws SQLException{return ShopState.defaults();}
    default boolean purchase(long user,String item,String request)throws SQLException{throw new IllegalArgumentException("购买不可用");}
    default void equipCosmetic(long user,String category,String item)throws SQLException{throw new IllegalArgumentException("装备不可用");}
    User register(String username,char[] password)throws SQLException;
    User authenticate(String username,char[] password)throws SQLException;
    Profile profile(long userId)throws SQLException;
    List<History> history(long userId)throws SQLException;
    List<Leader> leaderboard()throws SQLException;
    void selectTitle(long userId,String code)throws SQLException;
    boolean saveMatch(MatchResult result)throws SQLException;
    default boolean saveMatch(MatchResult result,BattleAnalysis analysis)throws SQLException{return saveMatch(result);}
    default boolean saveMatch(MatchResult result,BattleAnalysis analysis,territory.core.MapDefinition map)throws SQLException{return saveMatch(result,analysis);}
    default MatchReport report(long userId,String matchId)throws SQLException{throw new IllegalArgumentException("该历史对局没有详细分析数据");}
}
