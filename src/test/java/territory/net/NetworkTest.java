package territory.net;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.function.Predicate;

public final class NetworkTest {
    private static Snapshot await(BlockingQueue<Snapshot> queue,Predicate<Snapshot> predicate)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
        while(System.nanoTime()<end){Snapshot s=queue.poll(200,TimeUnit.MILLISECONDS);if(s!=null&&predicate.test(s))return s;}
        throw new AssertionError("Timed out waiting for network state");
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path database=Files.createTempDirectory("territory-network-").resolve("test.db");
        try(GameServer server=new GameServer(0,new territory.account.SqliteAccountRepository(database))){
            Thread serving=new Thread(()->{try{server.serve();}catch(IOException e){throw new RuntimeException(e);}},"test-server");serving.setDaemon(true);serving.start();
            AccountClient account=new AccountClient("127.0.0.1",server.port());char[] password="Network-test-Password!1".toCharArray();
            for(String name:new String[]{"TestBlue","TestOrange","TestIsolated","TestSpare"})account.register(name,password);
            var blueLogin=account.login("TestBlue",password);var orangeLogin=account.login("TestOrange",password);
            var isolatedLogin=account.login("TestIsolated",password);var spare=account.login("TestSpare",password);java.util.Arrays.fill(password,'\0');
            try(GameConnection unauthorized=new GameConnection("127.0.0.1",server.port(),"CREATE","forged")){throw new AssertionError("Unauthenticated room accepted");}catch(IOException expected){}
            try(GameConnection blue=new GameConnection("127.0.0.1",server.port(),"CREATE",blueLogin.token());
                GameConnection orange=new GameConnection("127.0.0.1",server.port(),"JOIN "+blue.room(),orangeLogin.token());
                GameConnection isolated=new GameConnection("127.0.0.1",server.port(),"CREATE",isolatedLogin.token())){
                check(blue.seat()==0&&orange.seat()==1,"Server assigns distinct player seats");
                check(blue.room().equals(orange.room()),"Room code matches");
                try(GameConnection rejected=new GameConnection("127.0.0.1",server.port(),"JOIN "+blue.room(),spare.token())){
                    throw new AssertionError("Full room accepted third player");
                }catch(IOException expected){}
                try(GameConnection rejected=new GameConnection("127.0.0.1",server.port(),"JOIN MISSING",spare.token())){
                    throw new AssertionError("Missing room accepted");
                }catch(IOException expected){}
                try(GameConnection duplicate=new GameConnection("127.0.0.1",server.port(),"CREATE",blueLogin.token())){throw new AssertionError("Same account in two active rooms");}catch(IOException expected){}
                var b=new LinkedBlockingQueue<Snapshot>();var o=new LinkedBlockingQueue<Snapshot>();var other=new LinkedBlockingQueue<Snapshot>();
                blue.start(b::offer,s->{});orange.start(o::offer,s->{});isolated.start(other::offer,s->{});
                Snapshot waiting=await(b,s->s.status().equals("WAITING")&&s.orangeName().equals("TestOrange"));
                blue.send("MAP RANDOM 42");Snapshot configured=await(b,s->s.status().equals("WAITING")&&s.mapData().equals(territory.core.MapGenerator.generate(42).encode()));Snapshot otherMap=await(o,s->s.mapData().equals(configured.mapData()));check(configured.cells().equals(otherMap.cells()),"Both clients share configured random map");orange.send("MAP FIXED");blue.send("MAP FIXED");await(b,s->s.mapData().equals(territory.core.MapDefinition.fixed().encode()));
                check(waiting.blue().x()==5&&waiting.orange().x()==54,"Waiting room does not simulate");
                check(waiting.blueName().equals("TestBlue")&&waiting.orangeName().equals("TestOrange"),"Server identity appears in snapshots");
                blue.send("LOADOUT HASTE OVERLOAD");blue.send("READY");blue.send("LOADOUT FROST RETREAT");blue.send("CAST 0");
                Snapshot blind=await(o,s->s.status().equals("WAITING")&&s.message().contains("蓝方 已准备"));
                check(blind.blue().abilities().isEmpty()&&blind.orange().abilities().isEmpty(),"Blind choices absent from wire before both ready");
                orange.send("LOADOUT RETREAT SHIELD");orange.send("READY");blue.send("MOVE UP");orange.send("MOVE DOWN");
                Snapshot countdown=await(b,s->s.status().equals("COUNTDOWN"));
                check(countdown.blue().abilities().get(0).type()==territory.core.SkillType.HASTE.ordinal()
                    &&countdown.blue().abilities().get(1).type()==territory.core.SkillType.OVERLOAD.ordinal(),"Ready locks selected skills and ignores later changes");
                check(countdown.orange().abilities().get(0).type()==territory.core.SkillType.RETREAT.ordinal(),"Other player's loadout revealed after locking");
                check(countdown.blue().haste()==0&&countdown.blue().energy()==20,"Preparation cannot cast skills");
                check(countdown.nodes().size()==5,"Fixed nodes synchronize to clients");
                Snapshot moved=await(b,s->s.status().equals("RUNNING")&&s.blue().y()<=18&&s.orange().y()>=22);
                Snapshot remote=await(o,s->s.remaining()==moved.remaining());
                check(moved.equals(remote),"Both clients receive identical authoritative snapshot");
                check(moved.blue().x()==5&&moved.orange().x()==54,"Each input controls only its assigned player");
                blue.send("CAST 2");await(b,s->s.blue().haste()>0&&s.blue().boostCooldown()>0);
                blue.send("CAST 1");
                Snapshot cast=await(b,s->s.blue().overload()>0);
                check(cast.blue().energy()<10&&cast.blue().abilities().get(1).cooldown()>29,"Server charges cost and starts cooldown");
                Snapshot castRemote=await(o,s->s.remaining()==cast.remaining());
                check(cast.equals(castRemote)&&cast.orange().overload()==0,"Skill effect synchronizes without affecting opponent");
                Snapshot untouched=await(other,s->s.status().equals("WAITING"));
                check(untouched.remaining()==180&&untouched.blue().x()==5,"Separate room is isolated");
                orange.close();Snapshot ended=await(b,s->s.status().equals("FINISHED"));
                check(ended.message().contains("蓝方"),"Disconnect awards opponent win");
                await(b,s->s.status().equals("FINISHED")&&s.message().contains("已保存"));
                var saved=account.dashboard(blueLogin.token());
                check(saved.profile().matches()==1&&saved.profile().wins()==1&&saved.profile().rating()==1200,"Friend settlement persists without Elo");
                check(saved.history().size()==1&&saved.profile().achievements().contains("FIRST_WIN"),"Match and achievement visible through authenticated API");
                check(account.dashboard(isolatedLogin.token()).history().isEmpty(),"Dashboard cannot expose another player's history");
                String reportId=saved.history().get(0).id();
                var battleReport=account.report(blueLogin.token(),reportId);
                check(battleReport.analysis().samples().size()>=2&&battleReport.blueName().equals("TestBlue"),"Authorized report served with sampled history");
                try{account.report(isolatedLogin.token(),reportId);throw new AssertionError("Other user read report");}catch(IOException expected){}
                account.selectTitle(blueLogin.token(),"FIRST_WIN");
                try{account.selectTitle(isolatedLogin.token(),"FIRST_WIN");throw new AssertionError("Locked title accepted over wire");}catch(IOException expected){}
                // Encoding round-trip includes immutable map, protected cores and trails.
                var bytes=new ByteArrayOutputStream();cast.write(new DataOutputStream(bytes));
                check(cast.equals(Snapshot.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())))),"Tactical snapshot round-trip");
                try(GameConnection rankedBlue=new GameConnection("127.0.0.1",server.port(),"MATCH",blueLogin.token());
                    GameConnection rankedOrange=new GameConnection("127.0.0.1",server.port(),"MATCH",orangeLogin.token())){
                    check(rankedBlue.room().equals(rankedOrange.room()),"Quick match pairs different accounts");
                    var rb=new LinkedBlockingQueue<Snapshot>();var ro=new LinkedBlockingQueue<Snapshot>();
                    rankedBlue.start(rb::offer,s->{});rankedOrange.start(ro::offer,s->{});
                    rankedBlue.send("READY");rankedOrange.send("READY");
                    Snapshot started=await(rb,s->s.status().equals("RUNNING"));
                    check(!territory.core.MapDefinition.decode(started.mapData()).version().equals("fixed-1"),"Ranked random map");check(started.blueName().contains("初战告捷"),"Selected title appears in next room");
                    rankedOrange.close();await(rb,s->s.status().equals("FINISHED")&&s.message().contains("已保存"));
                    saved=account.dashboard(blueLogin.token());
                    check(saved.profile().rating()==1216&&account.dashboard(orangeLogin.token()).profile().rating()==1184,"Ranked disconnect settles Elo on server");
                    check(saved.history().size()==2&&saved.history().stream().anyMatch(h->h.mode().equals("竞技匹配")),"Ranked history retained alongside friend matches");
                }
                try(GameConnection bothBlue=new GameConnection("127.0.0.1",server.port(),"MATCH",blueLogin.token());
                    GameConnection bothOrange=new GameConnection("127.0.0.1",server.port(),"MATCH",orangeLogin.token())){
                    var running=new LinkedBlockingQueue<Snapshot>();bothBlue.start(running::offer,s->{});bothOrange.start(s->{},s->{});
                    bothBlue.send("READY");bothOrange.send("READY");await(running,s->s.status().equals("RUNNING"));
                    bothBlue.close();bothOrange.close();
                    long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
                    do{saved=account.dashboard(blueLogin.token());if(saved.history().size()==3)break;Thread.sleep(50);}while(System.nanoTime()<deadline);
                    check(saved.history().size()==3&&saved.history().stream().anyMatch(h->h.result().equals("VOID")),"Both disconnect produces a persisted void match");
                    check(saved.profile().matches()==2&&saved.profile().rating()==1216,"Both disconnected match does not change stats or Elo");
                }
            }
            account.logout(blueLogin.token());try{account.dashboard(blueLogin.token());throw new AssertionError("Logged-out token accepted");}catch(IOException expected){}
        }
        System.out.println("PASS: authenticated TCP rooms, skills, isolation, match persistence, titles, ranked Elo and double-disconnect voiding");
    }
}
