package territory.net;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import territory.account.*;
/** Real sockets and settlement; reflection only accelerates the authoritative test clock. */
public final class MatchLoopTest {
    static Snapshot await(BlockingQueue<Snapshot> q,Predicate<Snapshot> p)throws Exception{long end=System.nanoTime()+8_000_000_000L;while(System.nanoTime()<end){Snapshot s=q.poll(100,TimeUnit.MILLISECONDS);if(s!=null&&p.test(s))return s;}throw new AssertionError("state timeout");}
    static Object room(GameServer s,String code)throws Exception{var f=GameServer.class.getDeclaredField("rooms");f.setAccessible(true);return ((Map<?,?>)f.get(s)).get(code);}
    static void set(Object o,String field,Object value)throws Exception{var f=o.getClass().getDeclaredField(field);f.setAccessible(true);f.set(o,value);}
    public static void main(String[] args)throws Exception{
        try(GameServer server=new GameServer(0,new SqliteAccountRepository(Files.createTempDirectory("loop-").resolve("test.db")))){
            Thread t=new Thread(()->{try{server.serve();}catch(Exception ignored){}});t.setDaemon(true);t.start();AccountClient a=new AccountClient("127.0.0.1",server.port());char[] pw="Loop-password-123".toCharArray();a.register("LoopBlue",pw);a.register("LoopOrange",pw);var b=a.login("LoopBlue",pw);var o=a.login("LoopOrange",pw);a.equip(b.token(),"TRAIL","trail_dash");
            try(GameConnection blue=new GameConnection("127.0.0.1",server.port(),"CREATE",b.token());GameConnection orange=new GameConnection("127.0.0.1",server.port(),"JOIN "+blue.room(),o.token())){
                var bq=new LinkedBlockingQueue<Snapshot>();var oq=new LinkedBlockingQueue<Snapshot>();blue.start(bq::offer,x->{});orange.start(oq::offer,x->{});Set<String> ids=new HashSet<>();
                for(int n=0;n<10;n++){
                    Snapshot waiting=await(bq,s->s.status().equals("WAITING")&&!ids.contains(s.matchId()));if(!waiting.blueStyle().contains("trail_dash"))throw new AssertionError("Continuous cosmetics lost");if(!ids.add(waiting.matchId()))throw new AssertionError("Reused match ID");
                    await(oq,s->s.status().equals("WAITING")&&s.matchId().equals(waiting.matchId()));blue.send("LOADOUT FROST RETREAT");orange.send("LOADOUT SHIELD OVERLOAD");blue.send("READY");orange.send("READY");Snapshot countdown=await(bq,s->s.matchId().equals(waiting.matchId())&&s.status().equals("COUNTDOWN"));if(countdown.countdown()<1||countdown.blue().abilities().size()!=2)throw new AssertionError("Countdown metadata");
                    Object room=room(server,blue.room());synchronized(room){set(room,"countdown",System.nanoTime()-3_100_000_000L);}await(bq,s->s.status().equals("RUNNING"));
                    synchronized(room){var f=room.getClass().getDeclaredField("engine");f.setAccessible(true);Object engine=f.get(room);set(engine,"elapsed",179.99);}
                    Snapshot finished=await(bq,s->s.matchId().equals(waiting.matchId())&&s.status().equals("FINISHED")&&s.message().contains("已保存"));
                    if(a.report(b.token(),finished.matchId()).id().equals("")||a.dashboard(b.token()).history().size()!=n+1)throw new AssertionError("Settlement identity/count");
                    if(n<9){for(int k=0;k<8;k++)blue.send("REMATCH "+finished.matchId());Thread.sleep(150);Snapshot still=await(bq,s->s.status().equals("FINISHED"));if(!still.matchId().equals(finished.matchId()))throw new AssertionError("One-sided restart");blue.send("CANCEL_REMATCH "+finished.matchId());await(bq,s->s.matchId().equals(finished.matchId())&&s.rematchMask()==0);blue.send("REMATCH "+finished.matchId());await(bq,s->s.matchId().equals(finished.matchId())&&s.rematchMask()==1);orange.send("REMATCH "+finished.matchId());}
                }
                if(a.dashboard(b.token()).profile().rating()!=1200)throw new AssertionError("Friend Elo changed");
            }
            for(int n=0;n<2;n++)try(GameConnection blue=new GameConnection("127.0.0.1",server.port(),"MATCH",b.token());GameConnection orange=new GameConnection("127.0.0.1",server.port(),"MATCH",o.token())){
                if(!blue.room().equals(orange.room()))throw new AssertionError("Ranked matching failed");var q=new LinkedBlockingQueue<Snapshot>();blue.start(q::offer,x->{});orange.start(x->{},x->{});blue.send("READY");orange.send("READY");await(q,s->s.status().equals("COUNTDOWN"));Object r=room(server,blue.room());synchronized(r){set(r,"countdown",System.nanoTime()-3_100_000_000L);}await(q,s->s.status().equals("RUNNING"));synchronized(r){var f=r.getClass().getDeclaredField("engine");f.setAccessible(true);set(f.get(r),"elapsed",179.99);}Snapshot result=await(q,s->s.status().equals("FINISHED")&&s.message().contains("已保存"));if(!result.ranked()||!a.report(b.token(),result.matchId()).id().equals(result.matchId()))throw new AssertionError("Ranked result identity");
            }
            if(a.dashboard(b.token()).history().size()!=12)throw new AssertionError("Ranked settlement count");
        }
        System.out.println("PASS: 10 friend matches, independent IDs, countdown, delayed peer, duplicate rematch, exact reports, no duplicate settlement, friend Elo unchanged");
    }
}
