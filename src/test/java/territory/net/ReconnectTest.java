package territory.net;

import territory.account.SqliteAccountRepository;
import java.nio.file.Files;
import java.util.concurrent.*;
import java.util.function.Predicate;
import java.io.*;

public final class ReconnectTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Snapshot await(BlockingQueue<Snapshot> queue,Predicate<Snapshot> predicate,int timeout)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(timeout);
        while(System.nanoTime()<end){Snapshot s=queue.poll(200,TimeUnit.MILLISECONDS);if(s!=null&&predicate.test(s))return s;}
        throw new AssertionError("Timed out waiting for reconnect state");
    }
    public static void main(String[] args)throws Exception{
        var repository=new SqliteAccountRepository(Files.createTempDirectory("territory-reconnect-").resolve("test.db"));
        try(GameServer server=new GameServer(0,repository)){
            Thread thread=new Thread(()->{try{server.serve();}catch(IOException e){throw new RuntimeException(e);}});thread.setDaemon(true);thread.start();
            AccountClient account=new AccountClient("127.0.0.1",server.port());char[] secret="Reconnect-test-Password!".toCharArray();
            account.register("ResumeBlue",secret);account.register("ResumeOrange",secret);
            var blueUser=account.login("ResumeBlue",secret);var orangeUser=account.login("ResumeOrange",secret);java.util.Arrays.fill(secret,'\0');account.equip(blueUser.token(),"TRAIL","trail_dash");
            try(GameConnection blue=new GameConnection("127.0.0.1",server.port(),"CREATE",blueUser.token());GameConnection orange=new GameConnection("127.0.0.1",server.port(),"JOIN "+blue.room(),orangeUser.token())){
                var b=new LinkedBlockingQueue<Snapshot>();var o=new LinkedBlockingQueue<Snapshot>();blue.start(b::offer,s->{});orange.start(o::offer,s->{});
                blue.send("READY");orange.send("READY");await(b,s->s.status().equals("RUNNING"),8);
                blue.send("CAST 0");await(b,s->s.blue().haste()>0,8);blue.simulateLinkLoss();
                Snapshot frozen=await(o,s->s.status().equals("RECONNECTING"),8);Thread.sleep(300);
                Snapshot later=await(o,s->s.status().equals("RECONNECTING"),8);
                check(frozen.remaining()==later.remaining()&&frozen.blue().energy()==later.blue().energy(),"Disconnected match freezes time and energy");
                try(GameConnection wrong=new GameConnection("127.0.0.1",server.port(),"RESUME "+blue.room(),orangeUser.token())){throw new AssertionError("Wrong user resumed missing seat");}catch(IOException expected){}
                try(GameConnection resumed=new GameConnection("127.0.0.1",server.port(),"RESUME "+blue.room(),blueUser.token())){
                    check(resumed.seat()==0&&resumed.room().equals(blue.room()),"Resume restores original seat and room");
                    var restored=new LinkedBlockingQueue<Snapshot>();resumed.start(restored::offer,s->{});Snapshot current=await(restored,s->s.status().equals("RUNNING"),8);
                    check(current.blueStyle().contains("trail_dash"),"Resume retains equipped cosmetics");check(current.blue().haste()>0&&current.blue().abilities().get(0).cooldown()>0&&current.blue().energy()<5,"Resume retains buffs, cooldown and energy");
                    resumed.send("MOVE UP");Snapshot moved=await(restored,s->s.blue().y()<current.blue().y(),8);
                    check(moved.blue().deaths()==current.blue().deaths(),"Reconnected player can steer without respawn");
                    orange.close();await(restored,s->s.status().equals("FINISHED")&&s.message().contains("已保存"),8);
                    check(account.dashboard(blueUser.token()).profile().matches()==1,"Resume causes only one final settlement");
                }
            }
            try(GameConnection blue=new GameConnection("127.0.0.1",server.port(),"CREATE",blueUser.token());GameConnection orange=new GameConnection("127.0.0.1",server.port(),"JOIN "+blue.room(),orangeUser.token())){
                var b=new LinkedBlockingQueue<Snapshot>();var o=new LinkedBlockingQueue<Snapshot>();blue.start(b::offer,s->{});orange.start(o::offer,s->{});blue.send("READY");orange.send("READY");await(b,s->s.status().equals("RUNNING"),8);
                long start=System.nanoTime();blue.simulateLinkLoss();await(o,s->s.status().equals("RECONNECTING"),8);
                Snapshot ended=await(o,s->s.status().equals("FINISHED")&&s.message().contains("已保存"),22);
                check((System.nanoTime()-start)/1e9>=14.5,"Unexpected loss receives the real fifteen-second grace period");
                check(ended.message().contains("橙方"),"Timeout awards connected opponent victory");
                try(GameConnection tooLate=new GameConnection("127.0.0.1",server.port(),"RESUME "+blue.room(),blueUser.token())){throw new AssertionError("Expired room resumed");}catch(IOException expected){}
            }
        }
        System.out.println("PASS: TCP reconnection: identity, freeze, state restoration, controls, single settlement and real 15-second timeout");
    }
}
