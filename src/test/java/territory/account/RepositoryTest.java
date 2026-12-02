package territory.account;

import territory.account.AccountData.*;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;

public final class RepositoryTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void reject(Runnable action,String message){try{action.run();throw new AssertionError(message);}catch(IllegalArgumentException expected){checks++;}}
    private static MatchResult result(String id,User a,User b,boolean ranked,MatchResult.Outcome outcome,int casts){
        return new MatchResult(id,a.id(),b.id(),ranked,outcome,"测试权威结算",Instant.now().toString(),180,2400,
            new MatchResult.Stats(1300,1,1,3,casts),new MatchResult.Stats(100,2,0,1,1));
    }
    public static void main(String[] args)throws Exception{
        Path file=Files.createTempDirectory("territory-repository-").resolve("test.db");
        var repo=new SqliteAccountRepository(file);char[] password="Test-only-Password!9".toCharArray();
        User a=repo.register("Alice",password),b=repo.register("Bobby",password),outsider=repo.register("Carol",password);
        check(repo.authenticate("aLiCe",password).equals(a),"Login is case insensitive");
        try{repo.register("ALICE",password);throw new AssertionError("Duplicate account");}catch(IllegalArgumentException expected){checks++;}
        try{repo.authenticate("Alice","badpass000".toCharArray());throw new AssertionError("Wrong password accepted");}catch(IllegalArgumentException expected){checks++;}
        try{repo.register("x' OR 1=1--",password);throw new AssertionError("Invalid username accepted");}catch(IllegalArgumentException expected){checks++;}
        try{repo.register("Short","123".toCharArray());throw new AssertionError("Short password accepted");}catch(IllegalArgumentException expected){checks++;}
        try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+file);Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT salt,password_hash FROM users ORDER BY id")){
            r.next();byte[] salt=r.getBytes(1),hash=r.getBytes(2);r.next();
            check(!Arrays.equals(salt,r.getBytes(1))&&!Arrays.equals(hash,r.getBytes(2)),"Same password uses distinct salt and hash");
            check(hash.length==32&&salt.length==16,"PBKDF2 key and salt sizes");
        }
        check(repo.profile(a.id()).rating()==1200,"Initial Elo");
        try{repo.selectTitle(a.id(),"FIRST_WIN");throw new AssertionError("Locked title equipped");}catch(IllegalArgumentException expected){checks++;}
        MatchResult first=result("unique-first",a,b,true,MatchResult.Outcome.BLUE,3);
        check(repo.saveMatch(first),"First settlement inserts");check(!repo.saveMatch(first),"Duplicate settlement ignored");
        check(repo.profile(a.id()).rating()==1216&&repo.profile(b.id()).rating()==1184,"Elo uses equal-strength K32");
        check(repo.profile(a.id()).matches()==1&&repo.history(a.id()).size()==1,"Duplicate creates no extra counters or rows");
        check(repo.history(a.id()).get(0).opponent().equals("Bobby")&&repo.history(b.id()).get(0).result().equals("LOSS"),"History reflects each player's perspective");
        check(repo.history(outsider.id()).isEmpty()&&repo.profile(outsider.id()).matches()==0,"Unrelated account remains isolated");
        check(repo.profile(a.id()).achievements().containsAll(List.of("FIRST_MATCH","FIRST_WIN","CONQUEROR","CUTTER")),"Achievements unlocked from server stats");
        check(!repo.profile(b.id()).achievements().contains("FIRST_WIN"),"Loser cannot unlock winner title");
        repo.selectTitle(a.id(),"FIRST_WIN");check(repo.profile(a.id()).title().equals("FIRST_WIN"),"Unlocked title selected");
        var reopened=new SqliteAccountRepository(file);check(reopened.authenticate("Alice",password).equals(a)&&reopened.profile(a.id()).title().equals("FIRST_WIN"),"Account, match and title survive repository restart");
        repo.saveMatch(result("friendly",a,b,false,MatchResult.Outcome.ORANGE,7));
        check(repo.profile(a.id()).rating()==1216&&repo.profile(b.id()).rating()==1184,"Friend games do not change rating");
        check(repo.profile(a.id()).achievements().contains("TACTICIAN"),"Cumulative skill achievement");
        repo.saveMatch(result("void",a,b,true,MatchResult.Outcome.VOID,100));
        check(repo.profile(a.id()).matches()==2&&repo.profile(a.id()).casts()==10&&repo.profile(a.id()).rating()==1216,"Void game does not advance stats or Elo");
        check(repo.history(a.id()).stream().anyMatch(h->h.result().equals("VOID")),"Void remains visible in history");

        int previous=repo.history(a.id()).size();
        try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+file);Statement s=c.createStatement()){
            s.execute("CREATE TRIGGER fail_second BEFORE INSERT ON participants WHEN NEW.user_id="+b.id()+" BEGIN SELECT RAISE(ABORT,'test rollback'); END");
        }
        MatchResult rollback=result("rollback",a,b,true,MatchResult.Outcome.BLUE,1);
        try{repo.saveMatch(rollback);throw new AssertionError("Expected failure");}catch(SQLException expected){checks++;}
        check(repo.history(a.id()).size()==previous&&repo.profile(a.id()).matches()==2&&repo.profile(a.id()).rating()==1216,"Failure on second player rolls back first player and match");
        try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+file);Statement s=c.createStatement()){s.execute("DROP TRIGGER fail_second");}
        check(repo.saveMatch(rollback),"Rolled-back match can retry");
        for(int i=0;i<7;i++)repo.saveMatch(result("veteran-"+i,a,b,false,MatchResult.Outcome.DRAW,0));
        check(repo.profile(a.id()).matches()==10&&repo.profile(a.id()).achievements().contains("VETERAN"),"Ten-match badge unlocks");
        check(repo.leaderboard().get(0).username().equals("Alice"),"Leaderboard sorted by rating");
        check(Rating.delta(1200,1200,.5)==0&&Rating.rank(999).equals("青铜")&&Rating.rank(1800).equals("王者"),"Draw Elo and rank boundaries");
        var service=new AccountService(repo);String token=service.login("Alice",password);
        check(service.require(token).equals(a),"Session resolves server-owned identity");service.logout(token);
        reject(()->service.require(token),"Logged-out session accepted");reject(()->service.require("forged"),"Forged token accepted");
        Arrays.fill(password,'\0');
        System.out.println("PASS: "+checks+" SQLite/account checks: hashes, persistence, Elo, isolation, titles, idempotence and atomic rollback");
    }
}
