package territory.account;

import territory.account.AccountData.*;
import java.sql.SQLException;
import java.util.List;
import territory.analysis.*;

public interface AccountRepository {
    User register(String username,char[] password)throws SQLException;
    User authenticate(String username,char[] password)throws SQLException;
    Profile profile(long userId)throws SQLException;
    List<History> history(long userId)throws SQLException;
    List<Leader> leaderboard()throws SQLException;
    void selectTitle(long userId,String code)throws SQLException;
    boolean saveMatch(MatchResult result)throws SQLException;
    default boolean saveMatch(MatchResult result,BattleAnalysis analysis)throws SQLException{return saveMatch(result);}
    default MatchReport report(long userId,String matchId)throws SQLException{throw new IllegalArgumentException("该历史对局没有详细分析数据");}
}
