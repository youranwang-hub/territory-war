package territory.account;

import territory.account.AccountData.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import territory.analysis.*;

/** Short-lived JDBC connections and prepared statements; settlement is one atomic transaction. */
public final class SqliteAccountRepository implements AccountRepository {
    private final String url;
    public SqliteAccountRepository(Path path)throws Exception{
        Path absolute=path.toAbsolutePath();boolean existing=Files.exists(absolute)&&Files.size(absolute)>0;Files.createDirectories(absolute.getParent());
        Class.forName("org.sqlite.JDBC");url="jdbc:sqlite:"+absolute;
        try(Connection c=open();Statement s=c.createStatement()){
            try(ResultSet version=s.executeQuery("PRAGMA user_version")){if(version.next()&&version.getInt(1)>5)throw new SQLException("数据库版本高于当前程序支持范围");}
            int previousVersion;try(ResultSet v=s.executeQuery("PRAGMA user_version")){previousVersion=v.next()?v.getInt(1):0;}
            if(existing&&previousVersion<5){Path backup=absolute.resolveSibling(absolute.getFileName()+".pre-v5-"+UUID.randomUUID()+".db");try(Statement copy=c.createStatement()){copy.execute("VACUUM INTO '"+backup.toString().replace("'","''")+"'");}}
            s.execute("PRAGMA journal_mode=WAL");
            c.setAutoCommit(false);try{
            s.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY, username TEXT NOT NULL, normalized TEXT UNIQUE NOT NULL, salt BLOB NOT NULL, password_hash BLOB NOT NULL, iterations INTEGER NOT NULL, rating INTEGER NOT NULL DEFAULT 1200, matches INTEGER NOT NULL DEFAULT 0, wins INTEGER NOT NULL DEFAULT 0, draws INTEGER NOT NULL DEFAULT 0, kills INTEGER NOT NULL DEFAULT 0, casts INTEGER NOT NULL DEFAULT 0, title TEXT NOT NULL DEFAULT 'NONE')");
            s.execute("CREATE TABLE IF NOT EXISTS matches (id TEXT PRIMARY KEY, ended_at TEXT NOT NULL, ranked INTEGER NOT NULL, outcome TEXT NOT NULL, reason TEXT NOT NULL, duration REAL NOT NULL, playable INTEGER NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS participants (match_id TEXT NOT NULL REFERENCES matches(id), user_id INTEGER NOT NULL REFERENCES users(id), opponent_id INTEGER NOT NULL REFERENCES users(id), result TEXT NOT NULL, area INTEGER NOT NULL, enemy_area INTEGER NOT NULL, kills INTEGER NOT NULL, deaths INTEGER NOT NULL, captures INTEGER NOT NULL, casts INTEGER NOT NULL, rating_delta INTEGER NOT NULL, PRIMARY KEY(match_id,user_id))");
            s.execute("CREATE TABLE IF NOT EXISTS achievements (user_id INTEGER NOT NULL REFERENCES users(id), code TEXT NOT NULL, unlocked_at TEXT NOT NULL, PRIMARY KEY(user_id,code))");
            s.execute("CREATE INDEX IF NOT EXISTS history_user ON participants(user_id,match_id)");
            s.execute("CREATE TABLE IF NOT EXISTS match_details(match_id TEXT PRIMARY KEY REFERENCES matches(id),blue_id INTEGER NOT NULL REFERENCES users(id),orange_id INTEGER NOT NULL REFERENCES users(id),payload BLOB NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS match_maps(match_id TEXT PRIMARY KEY REFERENCES matches(id), layout TEXT NOT NULL)");
            EconomyService.schema(s);
            s.execute("CREATE TABLE IF NOT EXISTS inventory(user_id INTEGER NOT NULL REFERENCES users(id),item_id TEXT NOT NULL,PRIMARY KEY(user_id,item_id))");
            s.execute("CREATE TABLE IF NOT EXISTS cosmetic_equipment(user_id INTEGER NOT NULL REFERENCES users(id),category TEXT NOT NULL,item_id TEXT NOT NULL,PRIMARY KEY(user_id,category))");
            s.execute("CREATE TABLE IF NOT EXISTS shop_receipts(user_id INTEGER NOT NULL REFERENCES users(id),request_id TEXT NOT NULL,item_id TEXT NOT NULL,coin_delta INTEGER NOT NULL CHECK(coin_delta<=0),PRIMARY KEY(user_id,request_id))");
            s.execute("PRAGMA user_version=5");c.commit();}catch(SQLException e){c.rollback();throw e;}
        }
    }
    private Connection open()throws SQLException{
        Connection c=DriverManager.getConnection(url);
        try(Statement s=c.createStatement()){s.execute("PRAGMA foreign_keys=ON");s.execute("PRAGMA busy_timeout=5000");}
        return c;
    }
    private String normalized(String username){
        if(username==null||!username.matches("[A-Za-z0-9_]{3,20}"))throw new IllegalArgumentException("用户名需为 3–20 位字母、数字或下划线");
        return username.toLowerCase(Locale.ROOT);
    }
    @Override public User register(String username,char[] password)throws SQLException{
        String name=normalized(username);
        if(password==null||password.length<8||password.length>128)throw new IllegalArgumentException("密码长度需为 8–128 个字符");
        byte[] salt=PasswordHasher.salt(),hash=PasswordHasher.hash(password,salt,PasswordHasher.ITERATIONS);
        try(Connection c=open();PreparedStatement s=c.prepareStatement("INSERT INTO users(username,normalized,salt,password_hash,iterations) VALUES(?,?,?,?,?)")){
            s.setString(1,username);s.setString(2,name);s.setBytes(3,salt);s.setBytes(4,hash);s.setInt(5,PasswordHasher.ITERATIONS);s.executeUpdate();
            try(PreparedStatement q=c.prepareStatement("SELECT id FROM users WHERE normalized=?")){q.setString(1,name);try(ResultSet r=q.executeQuery()){r.next();return new User(r.getLong(1),username);}}
        }catch(SQLException e){if(e.getErrorCode()==19)throw new IllegalArgumentException("用户名已存在");throw e;}
    }
    @Override public User authenticate(String username,char[] password)throws SQLException{
        String name=normalized(username);
        if(password==null||password.length>128)throw new IllegalArgumentException("用户名或密码错误");
        try(Connection c=open();PreparedStatement s=c.prepareStatement("SELECT id,username,salt,password_hash,iterations FROM users WHERE normalized=?")){
            s.setString(1,name);try(ResultSet r=s.executeQuery()){
                if(r.next()){
                    if(PasswordHasher.matches(password,r.getBytes(3),r.getInt(5),r.getBytes(4)))return new User(r.getLong(1),r.getString(2));
                }else PasswordHasher.hash(password,new byte[16],PasswordHasher.ITERATIONS);
            }
        }
        throw new IllegalArgumentException("用户名或密码错误");
    }
    private List<String> achievements(Connection c,long id)throws SQLException{
        List<String> result=new ArrayList<>();
        try(PreparedStatement s=c.prepareStatement("SELECT code FROM achievements WHERE user_id=? ORDER BY code")){
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){while(r.next())result.add(r.getString(1));}
        }return List.copyOf(result);
    }
    private Profile profile(Connection c,long id)throws SQLException{
        try(PreparedStatement s=c.prepareStatement("SELECT username,rating,matches,wins,draws,kills,casts,title FROM users WHERE id=?")){
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){
                if(!r.next())throw new IllegalArgumentException("账号不存在");int rating=r.getInt(2);
                var wallet=EconomyService.balance(c,id);return new Profile(r.getString(1),rating,Rating.rank(rating),r.getInt(3),r.getInt(4),r.getInt(5),r.getInt(6),r.getInt(7),r.getString(8),achievements(c,id),wallet[0],wallet[1]);
            }
        }
    }
    @Override public Profile profile(long id)throws SQLException{try(Connection c=open()){return profile(c,id);}}
    @Override public List<History> history(long id)throws SQLException{
        List<History> result=new ArrayList<>();
        try(Connection c=open();PreparedStatement s=c.prepareStatement("SELECT m.id,m.ended_at,u.username,m.ranked,p.result,p.area,p.enemy_area,p.kills,p.deaths,p.casts,p.rating_delta,m.reason FROM participants p JOIN matches m ON m.id=p.match_id JOIN users u ON u.id=p.opponent_id WHERE p.user_id=? ORDER BY m.ended_at DESC,m.id DESC LIMIT 50")){
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){while(r.next())result.add(new History(r.getString(1),r.getString(2),r.getString(3),r.getBoolean(4)?"竞技匹配":"好友房间",r.getString(5),r.getInt(6),r.getInt(7),r.getInt(8),r.getInt(9),r.getInt(10),r.getInt(11),r.getString(12),EconomyService.reward(c,r.getString(1),id)));}
        }return List.copyOf(result);
    }
    @Override public List<Leader> leaderboard()throws SQLException{
        List<Leader> result=new ArrayList<>();
        try(Connection c=open();PreparedStatement s=c.prepareStatement("SELECT username,rating,matches,wins,title FROM users ORDER BY rating DESC,normalized ASC LIMIT 50");ResultSet r=s.executeQuery()){
            while(r.next())result.add(new Leader(result.size()+1,r.getString(1),r.getInt(2),Rating.rank(r.getInt(2)),r.getInt(3),r.getInt(4),r.getString(5)));
        }return List.copyOf(result);
    }
    @Override public void selectTitle(long id,String code)throws SQLException{
        if(!code.equals("NONE")){
            try{Achievement.valueOf(code);}catch(IllegalArgumentException e){throw new IllegalArgumentException("称号不存在");}
        }
        try(Connection c=open();PreparedStatement s=c.prepareStatement("UPDATE users SET title=? WHERE id=? AND (?='NONE' OR EXISTS(SELECT 1 FROM achievements WHERE user_id=? AND code=?))")){
            s.setString(1,code);s.setLong(2,id);s.setString(3,code);s.setLong(4,id);s.setString(5,code);
            if(s.executeUpdate()!=1)throw new IllegalArgumentException("该称号尚未解锁");
        }
    }
    @Override public boolean saveMatch(MatchResult match)throws SQLException{return saveMatch(match,null);}
    @Override public boolean saveMatch(MatchResult match,BattleAnalysis analysis)throws SQLException{return saveMatch(match,analysis,null);}
    @Override public synchronized boolean saveMatch(MatchResult match,BattleAnalysis analysis,territory.core.MapDefinition map)throws SQLException{
        try(Connection c=open()){
            c.setAutoCommit(false);
            try{
                try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM matches WHERE id=?")){
                    s.setString(1,match.id());try(ResultSet r=s.executeQuery()){if(r.next()){c.rollback();return false;}}
                }
                Profile blue=profile(c,match.blueId()),orange=profile(c,match.orangeId());
                boolean valid=match.outcome()!=MatchResult.Outcome.VOID;
                double score=match.outcome()==MatchResult.Outcome.BLUE?1:match.outcome()==MatchResult.Outcome.ORANGE?0:.5;
                int delta=valid&&match.ranked()?Rating.delta(blue.rating(),orange.rating(),score):0;
                try(PreparedStatement s=c.prepareStatement("INSERT INTO matches VALUES(?,?,?,?,?,?,?)")){
                    s.setString(1,match.id());s.setString(2,match.endedAt());s.setBoolean(3,match.ranked());s.setString(4,match.outcome().name());s.setString(5,match.reason());s.setDouble(6,match.duration());s.setInt(7,match.playable());s.executeUpdate();
                }
                saveParticipant(c,match,match.blueId(),match.orangeId(),match.blue(),match.orange(),score,delta,valid);
                saveParticipant(c,match,match.orangeId(),match.blueId(),match.orange(),match.blue(),1-score,-delta,valid);
                EconomyService.settle(c,match,match.blueId(),match.orangeId(),match.blue(),score==1,blue.achievements(),achievements(c,match.blueId()));
                EconomyService.settle(c,match,match.orangeId(),match.blueId(),match.orange(),score==0,orange.achievements(),achievements(c,match.orangeId()));
                if(analysis!=null)try(PreparedStatement s=c.prepareStatement("INSERT INTO match_details VALUES(?,?,?,?)")){
                    s.setString(1,match.id());s.setLong(2,match.blueId());s.setLong(3,match.orangeId());
                    try{s.setBytes(4,AnalysisWire.encode(analysis));}catch(java.io.IOException e){throw new SQLException("Analysis encoding failed",e);}s.executeUpdate();
                }
                if(map!=null)try(PreparedStatement ms=c.prepareStatement("INSERT INTO match_maps VALUES(?,?)")){ms.setString(1,match.id());ms.setString(2,map.encode());ms.executeUpdate();}
                c.commit();return true;
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    @Override public MatchReport report(long userId,String matchId)throws SQLException{
        String sql="SELECT m.ended_at,ub.username,uo.username,m.ranked,m.outcome,m.reason,m.duration,d.blue_id,d.payload,b.area,b.deaths,b.kills,b.captures,b.casts,o.area,o.deaths,o.kills,o.captures,o.casts FROM match_details d JOIN matches m ON m.id=d.match_id JOIN users ub ON ub.id=d.blue_id JOIN users uo ON uo.id=d.orange_id JOIN participants b ON b.match_id=m.id AND b.user_id=d.blue_id JOIN participants o ON o.match_id=m.id AND o.user_id=d.orange_id WHERE m.id=? AND (d.blue_id=? OR d.orange_id=?)";
        try(Connection c=open();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,matchId);s.setLong(2,userId);s.setLong(3,userId);try(ResultSet r=s.executeQuery()){
                if(!r.next())throw new IllegalArgumentException("该对局无详细分析数据，或你不是对局参与者");
                try{return new MatchReport(matchId,r.getString(1),r.getString(2),r.getString(3),r.getBoolean(4)?"竞技匹配":"好友房间",r.getString(5),r.getString(6),r.getDouble(7),r.getLong(8)==userId?0:1,
                    new MatchResult.Stats(r.getInt(10),r.getInt(11),r.getInt(12),r.getInt(13),r.getInt(14)),new MatchResult.Stats(r.getInt(15),r.getInt(16),r.getInt(17),r.getInt(18),r.getInt(19)),AnalysisWire.decode(r.getBytes(9)),readMap(c,matchId));}
                catch(java.io.IOException e){throw new SQLException("Analysis decoding failed",e);}
            }
        }
    }
    private territory.core.MapDefinition readMap(Connection c,String id)throws SQLException,java.io.IOException{try(PreparedStatement s=c.prepareStatement("SELECT layout FROM match_maps WHERE match_id=?")){s.setString(1,id);try(ResultSet r=s.executeQuery()){return r.next()?territory.core.MapDefinition.decode(r.getString(1)):null;}}}
    @Override public ShopState shop(long user)throws SQLException{try(Connection c=open()){return shop(c,user);}}
    private ShopState shop(Connection c,long user)throws SQLException{
        var owned=new java.util.LinkedHashSet<String>();for(var item:ShopCatalog.ITEMS)if(item.price()==0)owned.add(item.id());try(var s=c.prepareStatement("SELECT item_id FROM inventory WHERE user_id=?")){s.setLong(1,user);try(var r=s.executeQuery()){while(r.next())owned.add(r.getString(1));}}
        String[] equipped=ShopCatalog.defaults().split(",");try(var s=c.prepareStatement("SELECT category,item_id FROM cosmetic_equipment WHERE user_id=?")){s.setLong(1,user);try(var r=s.executeQuery()){while(r.next()){int slot=ShopCatalog.CATEGORIES.indexOf(r.getString(1));if(slot>=0&&owned.contains(r.getString(2)))equipped[slot]=r.getString(2);}}}return new ShopState(ShopCatalog.ITEMS,new java.util.ArrayList<>(owned),String.join(",",equipped));
    }
    @Override public synchronized boolean purchase(long user,String itemId,String request)throws SQLException{
        var item=ShopCatalog.require(itemId);try{if(!UUID.fromString(request).toString().equals(request))throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw new IllegalArgumentException("购买请求ID无效");}
        try(Connection c=open()){c.setAutoCommit(false);try{
            // Acquire the SQLite writer before reading ownership or receipt state.
            try(var s=c.prepareStatement("UPDATE economy SET coins=coins WHERE user_id=?")){s.setLong(1,user);if(s.executeUpdate()!=1)throw new IllegalArgumentException("账号不存在");}
            try(var s=c.prepareStatement("SELECT item_id FROM shop_receipts WHERE user_id=? AND request_id=?")){s.setLong(1,user);s.setString(2,request);try(var r=s.executeQuery()){if(r.next()){if(!r.getString(1).equals(itemId))throw new IllegalArgumentException("请求ID已用于其他商品");c.rollback();return false;}}}
            boolean owned=shop(c,user).owned().contains(itemId);int cost=owned?0:item.price();
            try(var s=c.prepareStatement("UPDATE economy SET coins=coins-? WHERE user_id=? AND coins>=?")){s.setInt(1,cost);s.setLong(2,user);s.setInt(3,cost);if(s.executeUpdate()!=1)throw new IllegalArgumentException("疆域币余额不足");}
            if(!owned)try(var s=c.prepareStatement("INSERT INTO inventory VALUES(?,?)")){s.setLong(1,user);s.setString(2,itemId);s.executeUpdate();}
            try(var s=c.prepareStatement("INSERT INTO shop_receipts VALUES(?,?,?,?)")){s.setLong(1,user);s.setString(2,request);s.setString(3,itemId);s.setInt(4,-cost);s.executeUpdate();}c.commit();return !owned;
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }
    @Override public synchronized void equipCosmetic(long user,String category,String itemId)throws SQLException{
        var item=ShopCatalog.require(itemId);if(!item.category().equals(category))throw new IllegalArgumentException("装备槽位不匹配");
        try(Connection c=open()){c.setAutoCommit(false);try{try(var s=c.prepareStatement("UPDATE economy SET coins=coins WHERE user_id=?")){s.setLong(1,user);if(s.executeUpdate()!=1)throw new IllegalArgumentException("账号不存在");}if(!shop(c,user).owned().contains(itemId))throw new IllegalArgumentException("尚未拥有该商品");try(var s=c.prepareStatement("INSERT INTO cosmetic_equipment VALUES(?,?,?) ON CONFLICT(user_id,category) DO UPDATE SET item_id=excluded.item_id")){s.setLong(1,user);s.setString(2,category);s.setString(3,itemId);s.executeUpdate();}c.commit();}catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }
    private void saveParticipant(Connection c,MatchResult match,long id,long opponent,MatchResult.Stats own,MatchResult.Stats other,double score,int delta,boolean valid)throws SQLException{
        String result=!valid?"VOID":score==1?"WIN":score==0?"LOSS":"DRAW";
        try(PreparedStatement s=c.prepareStatement("INSERT INTO participants VALUES(?,?,?,?,?,?,?,?,?,?,?)")){
            s.setString(1,match.id());s.setLong(2,id);s.setLong(3,opponent);s.setString(4,result);s.setInt(5,own.area());s.setInt(6,other.area());
            s.setInt(7,own.kills());s.setInt(8,own.deaths());s.setInt(9,own.captures());s.setInt(10,own.casts());s.setInt(11,delta);s.executeUpdate();
        }
        if(!valid)return;
        try(PreparedStatement s=c.prepareStatement("UPDATE users SET rating=rating+?,matches=matches+1,wins=wins+?,draws=draws+?,kills=kills+?,casts=casts+? WHERE id=?")){
            s.setInt(1,delta);s.setInt(2,score==1?1:0);s.setInt(3,score==.5?1:0);s.setInt(4,own.kills());s.setInt(5,own.casts());s.setLong(6,id);s.executeUpdate();
        }
        Profile profile=profile(c,id);
        unlock(c,id,Achievement.FIRST_MATCH,match.endedAt());
        if(score==1)unlock(c,id,Achievement.FIRST_WIN,match.endedAt());
        if(profile.matches()>=10)unlock(c,id,Achievement.VETERAN,match.endedAt());
        if(own.area()*2>=match.playable())unlock(c,id,Achievement.CONQUEROR,match.endedAt());
        if(profile.kills()>=1)unlock(c,id,Achievement.CUTTER,match.endedAt());
        if(profile.casts()>=10)unlock(c,id,Achievement.TACTICIAN,match.endedAt());
    }
    private void unlock(Connection c,long id,Achievement achievement,String time)throws SQLException{
        try(PreparedStatement s=c.prepareStatement("INSERT OR IGNORE INTO achievements VALUES(?,?,?)")){
            s.setLong(1,id);s.setString(2,achievement.name());s.setString(3,time);s.executeUpdate();
        }
    }
}
