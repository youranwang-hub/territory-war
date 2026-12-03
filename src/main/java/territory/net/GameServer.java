package territory.net;

import territory.core.*;
import territory.account.*;
import territory.account.AccountData.*;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import territory.analysis.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** TCP rooms with one authoritative simulation scheduler and bounded outbound queues. */
public final class GameServer implements AutoCloseable {
    public static final String VERSION="TERRITORY/10";
    private final ServerSocket listener;
    private final Map<String,Room> rooms=new HashMap<>();
    private final Set<Socket> sockets=ConcurrentHashMap.newKeySet();
    private final ExecutorService io=Executors.newCachedThreadPool();
    private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor();
    private final Semaphore capacity=new Semaphore(64);
    private final Semaphore authenticationSlots=new Semaphore(4);
    private final AccountService accounts;
    private final ExecutorService persistence=Executors.newSingleThreadExecutor();
    private final Map<Long,Peer> activeUsers=new ConcurrentHashMap<>();
    private volatile boolean closed;
    public GameServer(int port) throws Exception {this(port,new SqliteAccountRepository(Path.of(System.getProperty("territory.db","data/territory-war.db"))));}
    public GameServer(int port,AccountRepository repository) throws IOException {
        accounts=new AccountService(repository);
        listener=new ServerSocket(port);
        clock.scheduleAtFixedRate(this::tick,0,50,TimeUnit.MILLISECONDS);
    }
    public int port(){return listener.getLocalPort();}
    public void serve() throws IOException {
        while(!closed) {
            Socket socket;
            try { socket=listener.accept(); } catch(SocketException e){if(closed)return;throw e;}
            if(!capacity.tryAcquire()){socket.close();continue;}
            sockets.add(socket);io.execute(()->handle(socket));
        }
    }
    private void handle(Socket socket) {
        Peer peer=null;
        try {
            socket.setTcpNoDelay(true);socket.setSoTimeout(10000);
            DataInputStream in=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            DataOutputStream out=new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            if(!VERSION.equals(in.readUTF())){out.writeUTF("ERROR 协议版本不同，请更新客户端");out.flush();return;}
            String request=in.readUTF();
            if(Set.of("REGISTER","LOGIN","DASHBOARD","TITLE","LOGOUT","REPORT","BUY","EQUIP").contains(request)){
                accountRequest(request,in,out);return;
            }
            User user;
            String display;
            try{
                user=accounts.require(in.readUTF());Profile profile=accounts.repository().profile(user.id());
                display=user.username()+(profile.title().equals("NONE")?"":" · "+Achievement.valueOf(profile.title()).title());
            }catch(IllegalArgumentException e){out.writeUTF("ERROR "+e.getMessage());out.flush();return;}
            catch(SQLException e){out.writeUTF("ERROR 数据库暂时不可用");out.flush();return;}
            synchronized(rooms) {
                boolean resuming=request.startsWith("RESUME ");
                Peer existing=activeUsers.get(user.id());
                if(!resuming&&existing!=null&&!existing.socket.isClosed()&&existing.room.ended==0){out.writeUTF("ERROR 该账号已在另一房间中");out.flush();return;}
                if(!resuming&&existing!=null&&existing.room.ended!=0){existing.departing=true;existing.close();existing.room.disconnected(existing);}
                Room room;
                if(resuming)room=rooms.get(request.substring(7).toUpperCase(Locale.ROOT));
                else if(request.equals("CREATE")||request.equals("MATCH")) {
                    room=request.equals("MATCH")?rooms.values().stream().filter(r->r.ranked&&r.canMatch()).findFirst().orElse(null):null;
                    if(room==null){
                    String code;
                    do {code=UUID.randomUUID().toString().substring(0,6).toUpperCase(Locale.ROOT);}while(rooms.containsKey(code));
                    room=new Room(code,request.equals("MATCH"));rooms.put(code,room);
                    }
                } else if(request.startsWith("JOIN ")) {room=rooms.get(request.substring(5).toUpperCase(Locale.ROOT));if(room!=null&&room.ranked)room=null;}
                else room=null;
                if(room==null || (!resuming&&room.full())) {out.writeUTF("ERROR 房间不存在或已满");out.flush();return;}
                synchronized(room) {
                    int seat=resuming?room.resumeSeat(user.id()):room.peers[0]==null?0:1;
                    if(seat<0){out.writeUTF("ERROR 对局已结束或没有可恢复席位");out.flush();return;}
                    out.writeUTF("OK");out.writeUTF(room.code);out.writeInt(seat);out.flush();
                    peer=new Peer(socket,out,room,seat,user,display);Profile info=accounts.repository().profile(user.id());peer.style=accounts.repository().shop(user.id()).equipped();peer.rank=info.rank();peer.rating=info.rating();room.peers[seat]=peer;activeUsers.put(user.id(),peer);
                    if(resuming){peer.ready=true;room.disconnected[seat]=false;if(!room.disconnected[0]&&!room.disconnected[1]){room.status="RUNNING";room.disconnectAt=0;room.disconnectDeadline=0;room.last=System.nanoTime();}}
                }
            }
            Peer active=peer;io.execute(active::writeLoop);
            while(!closed && !socket.isClosed()) {
                String command=in.readUTF();
                synchronized(peer.room) {
                    if(command.startsWith("ROUND ")){String[] envelope=command.split(" ",3);if(envelope.length!=3)throw new IOException("Invalid round command");if(!envelope[1].equals(peer.room.matchId))continue;command=envelope[2];}
                    else if(!command.equals("LEAVE")&&!command.equals("PING")&&!peer.initialMatch.equals(peer.room.matchId))continue;
                    if(command.equals("LEAVE")){peer.departing=true;return;}
                    else if(command.startsWith("MAP ")){if(peer.seat==0&&!peer.room.ranked&&peer.room.status.equals("WAITING")&&!peer.ready&&(peer.room.peers[1]==null||!peer.room.peers[1].ready)){String[] parts=command.split(" ");try{boolean random=parts.length==3&&parts[1].equals("RANDOM");if(!random&&!command.equals("MAP FIXED"))throw new IllegalArgumentException();MapDefinition layout=random?MapGenerator.generate(Long.parseLong(parts[2])):MapDefinition.fixed();peer.room.randomMap=random;peer.room.engine=new GameEngine(new Random(),layout);peer.room.collector=new BattleCollector();peer.room.engine.addObserver(peer.room.collector);}catch(IllegalArgumentException invalid){peer.room.notice="地图配置无效";}}}
                    else if(command.startsWith("CANCEL_REMATCH ")){if(!peer.room.ranked&&peer.room.status.equals("FINISHED")&&command.substring(15).equals(peer.room.matchId))peer.rematch=false;}
                    else if(command.startsWith("REMATCH ")){if(!peer.room.ranked&&peer.room.status.equals("FINISHED")&&command.substring(8).equals(peer.room.matchId))peer.rematch=true;}
                    else if(command.equals("READY") && peer.room.status.equals("WAITING"))peer.ready=true;
                    else if(command.startsWith("LOADOUT ")) {
                        if(peer.room.status.equals("WAITING")&&!peer.ready) {
                            String[] parts=command.split(" ");
                            try{
                                if(parts.length!=3)throw new IllegalArgumentException();
                                peer.room.engine.equip(peer.seat==0?Owner.BLUE:Owner.ORANGE,SkillType.valueOf(parts[1]),SkillType.valueOf(parts[2]));
                            }catch(IllegalArgumentException e){throw new IOException("Invalid loadout");}
                        }
                    } else if(command.startsWith("CAST ")) {
                        if(peer.room.status.equals("RUNNING")) {
                            try{int slot=Integer.parseInt(command.substring(5));if(slot<0||slot>2)throw new IllegalArgumentException();peer.pendingCast[slot]=true;}
                            catch(IllegalArgumentException e){throw new IOException("Invalid skill slot");}
                        }
                    }
                    else if(command.startsWith("MOVE ")) {
                        try {peer.direction=Direction.valueOf(command.substring(5));}
                        catch(IllegalArgumentException e){throw new IOException("Invalid direction");}
                    } else if(!command.equals("PING")&&!command.equals("READY"))throw new IOException("Unknown command");
                }
            }
        } catch(IOException | SQLException e) { /* Disconnection is resolved by the authoritative room. */ }
        finally {
            if(peer!=null){peer.room.disconnected(peer);activeUsers.remove(peer.user.id(),peer);}
            sockets.remove(socket);try{socket.close();}catch(IOException ignored){}capacity.release();
        }
    }
    private void accountRequest(String request,DataInputStream in,DataOutputStream out)throws IOException{
        boolean permit=false;
        try{
            if(request.equals("REGISTER")||request.equals("LOGIN")){
                String username=in.readUTF();char[] password=in.readUTF().toCharArray();
                try{
                    permit=authenticationSlots.tryAcquire();if(!permit)throw new IllegalArgumentException("登录请求繁忙，请稍后重试");
                    if(request.equals("REGISTER")){accounts.repository().register(username,password);out.writeUTF("OK");}
                    else{String token=accounts.login(username,password);out.writeUTF("OK");out.writeUTF(accounts.require(token).username());out.writeUTF(token);}
                }finally{Arrays.fill(password,'\0');}
            }else{
                String token=in.readUTF();User user=accounts.require(token);
                if(request.equals("DASHBOARD")){
                    Dashboard dashboard=new Dashboard(accounts.repository().profile(user.id()),accounts.repository().history(user.id()),accounts.repository().leaderboard(),accounts.repository().shop(user.id()));
                    out.writeUTF("OK");AccountWire.write(out,dashboard);
                }else if(request.equals("BUY")){accounts.repository().purchase(user.id(),in.readUTF(),in.readUTF());out.writeUTF("OK");}
                else if(request.equals("EQUIP")){String category=in.readUTF(),item=in.readUTF();Peer active=activeUsers.get(user.id());if(active!=null&&!active.socket.isClosed()){synchronized(active.room){if(active.room.ended==0)throw new IllegalArgumentException("请在对局结束或离开房间后装备");active.room.cosmeticChanges++;}try{accounts.repository().equipCosmetic(user.id(),category,item);String style=accounts.repository().shop(user.id()).equipped();synchronized(active.room){active.style=style;}}finally{synchronized(active.room){active.room.cosmeticChanges--;}}}else{ synchronized(rooms){for(Room room:rooms.values())synchronized(room){if(room.ended==0&&room.started)for(Peer member:room.peers)if(member!=null&&member.user.id()==user.id())throw new IllegalArgumentException("重连中的对局不能更换装备");}}accounts.repository().equipCosmetic(user.id(),category,item);}out.writeUTF("OK");}
                else if(request.equals("REPORT")){MatchReport report=accounts.repository().report(user.id(),in.readUTF());out.writeUTF("OK");ReportWire.write(out,report);}
                else if(request.equals("TITLE")){accounts.repository().selectTitle(user.id(),in.readUTF());out.writeUTF("OK");}
                else{accounts.logout(token);out.writeUTF("OK");}
            }
        }catch(IllegalArgumentException e){out.writeUTF("ERROR "+e.getMessage());}
        catch(SQLException e){System.err.println("Account database operation failed: "+e.getMessage());out.writeUTF("ERROR 数据库操作失败，请稍后重试");}
        finally{if(permit)authenticationSlots.release();}
        out.flush();
    }
    private void tick() {
        synchronized(rooms) {
            for(Room room:List.copyOf(rooms.values())) {
                try{room.tick();}catch(RuntimeException e){room.abort("服务器逻辑异常，本局作废");e.printStackTrace();}
                if(room.expired())rooms.remove(room.code);
            }
        }
    }
    private final class Room {
        boolean randomMap;int cosmeticChanges;
        final String code;final Peer[] peers=new Peer[2];GameEngine engine=new GameEngine();
        BattleCollector collector=new BattleCollector();
        String matchId=UUID.randomUUID().toString();final boolean ranked;
        final boolean[] disconnected=new boolean[2];
        String status="WAITING",notice="等待另一名玩家加入并准备";
        long last=System.nanoTime(), countdown,created=last,disconnectAt,disconnectDeadline;
        volatile long ended;
        boolean started,saved;String outcome="",saveNotice="";
        Room(String code,boolean ranked){this.code=code;this.ranked=ranked;randomMap=ranked;if(ranked)engine=new GameEngine(new Random(),MapGenerator.generate(new Random().nextLong()));engine.addObserver(collector);}
        synchronized boolean canMatch(){return !full()&&status.equals("WAITING")&&peers[0]!=null&&!peers[0].socket.isClosed();}
        synchronized boolean full(){return peers[0]!=null&&peers[1]!=null || ended!=0;}
        synchronized int resumeSeat(long id){
            if(ended!=0||!status.equals("RECONNECTING")||System.nanoTime()>=disconnectDeadline)return -1;
            for(int i=0;i<2;i++)if(peers[i]!=null&&peers[i].user.id()==id&&disconnected[i]&&!peers[i].departing)return i;return -1;
        }
        synchronized void disconnected(Peer p) {
            if(peers[p.seat]!=p)return;
            disconnected[p.seat]=true;if(ended!=0){notice="对方已离开，返回大厅或重新匹配";if(peers[1-p.seat]!=null)peers[1-p.seat].rematch=false;}
            if(ended==0){
                if(started){
                    long now=System.nanoTime();
                    if(disconnectAt==0){disconnectAt=now;disconnectDeadline=now+(p.departing?250_000_000L:15_000_000_000L);}
                    else if(p.departing)disconnectDeadline=Math.min(disconnectDeadline,now+250_000_000L);
                    status="RECONNECTING";
                }
                else abort("准备阶段有玩家退出，房间已解散");
            }
        }
        synchronized void abort(String reason){complete(reason,MatchResult.Outcome.VOID);}
        synchronized void complete(String reason,MatchResult.Outcome outcome){complete(reason,outcome,outcome==MatchResult.Outcome.VOID?MatchResult.EndCode.VOID:MatchResult.EndCode.FORFEIT);}
        synchronized void complete(String reason,MatchResult.Outcome outcome,MatchResult.EndCode endCode){
            if(ended!=0)return;
            status="FINISHED";this.outcome=outcome.name();notice=reason;ended=System.nanoTime();
            if(!started)return;
            MatchResult result=new MatchResult(matchId,peers[0].user.id(),peers[1].user.id(),ranked,outcome,reason,Instant.now().toString(),
                180-engine.remaining(),(int)engine.map().cells().stream().filter(engine.map()::passable).count(),stats(engine.blue()),stats(engine.orange()),endCode);
            collector.onSample(180-engine.remaining(),result.blue().area(),result.orange().area());
            collector.onEvent(180-engine.remaining(),Owner.NONE,"RESULT",reason);
            BattleAnalysis analysis=collector.snapshot(result.playable());MapDefinition mapDefinition=engine.definition();
            saveNotice=" · 战绩保存中";
            persistence.execute(()->{
                for(int attempt=0;attempt<3;attempt++){
                    try{accounts.repository().saveMatch(result,analysis,mapDefinition);synchronized(this){saved=true;saveNotice=ranked?" · 竞技战绩已保存":" · 战绩已保存（好友局不计积分）";}return;}
                    catch(SQLException e){System.err.println("Settlement failed for "+matchId+": "+e.getMessage());
                        try{Thread.sleep(200L*(attempt+1));}catch(InterruptedException interrupted){Thread.currentThread().interrupt();break;}}
                }
                synchronized(this){saveNotice=" · 战绩保存失败，请联系服务端管理员";}
            });
        }
        MatchResult.Stats stats(Player p){return new MatchResult.Stats(engine.map().count(p.owner()),p.deaths(),p.kills(),p.captures(),p.casts());}
        synchronized boolean expired(){return ended!=0 && (ranked||disconnected[0]||disconnected[1])&&System.nanoTime()-ended>TimeUnit.SECONDS.toNanos(120);}
        void restart(){engine=new GameEngine(new Random(),randomMap?MapGenerator.generate(new Random().nextLong()):MapDefinition.fixed());collector=new BattleCollector();engine.addObserver(collector);matchId=UUID.randomUUID().toString();status="WAITING";outcome="";notice="双方再次选技并准备";saveNotice="";saved=false;started=false;ended=0;disconnectAt=0;disconnectDeadline=0;created=last=System.nanoTime();for(Peer p:peers){p.ready=false;p.rematch=false;p.direction=null;Arrays.fill(p.pendingCast,false);p.snapshots.clear();}}

        synchronized void tick() {
            if(!ranked&&ended!=0&&saved&&cosmeticChanges==0&&!disconnected[0]&&!disconnected[1]&&peers[0]!=null&&peers[1]!=null&&peers[0].rematch&&peers[1].rematch)restart();
            long now=System.nanoTime();double delta=(now-last)/1e9;last=now;
            if(ended==0&&disconnectAt!=0&&now>=disconnectDeadline){
                if(disconnected[0]&&disconnected[1])complete("双方断线，本局作废",MatchResult.Outcome.VOID);
                else complete("玩家退出或重连超时 · "+(disconnected[0]?"橙方":"蓝方")+"获胜",disconnected[0]?MatchResult.Outcome.ORANGE:MatchResult.Outcome.BLUE);
            }
            if(status.equals("RECONNECTING"))notice="连接中断 · 等待重连 "+Math.max(0,(long)Math.ceil((disconnectDeadline-now)/1e9))+" 秒 · 对局已暂停";
            if(status.equals("WAITING") && peers[0]!=null && peers[1]!=null && peers[0].ready && peers[1].ready) {
                status="COUNTDOWN";countdown=now;engine.lockLoadouts();
            }
            if(status.equals("COUNTDOWN")) {
                notice="双方已准备 · "+Math.max(1,3-(now-countdown)/1_000_000_000L)+" 秒后开始";
                if(now-countdown>=3_000_000_000L){status="RUNNING";started=true;delta=0;}
            }
            if(status.equals("RUNNING")&&disconnectAt==0) {
                for(int seat=0;seat<2;seat++)for(int slot=0;slot<3;slot++)if(peers[seat].pendingCast[slot]){
                    if(slot==2)engine.boost(seat==0?Owner.BLUE:Owner.ORANGE);else engine.cast(seat==0?Owner.BLUE:Owner.ORANGE,slot);peers[seat].pendingCast[slot]=false;
                }
                if(peers[0].direction!=null)engine.blue().request(peers[0].direction);
                if(peers[1].direction!=null)engine.orange().request(peers[1].direction);
                peers[0].direction=null;peers[1].direction=null;
                engine.update(delta);notice=engine.message();
                if(engine.finished()){
                    int blue=engine.map().count(Owner.BLUE),orange=engine.map().count(Owner.ORANGE);
                    complete(engine.message(),blue==orange?MatchResult.Outcome.DRAW:blue>orange?MatchResult.Outcome.BLUE:MatchResult.Outcome.ORANGE,MatchResult.EndCode.NORMAL);
                }
            }
            if(status.equals("WAITING"))notice="等待双方准备 · 蓝方 "+ready(0)+" / 橙方 "+ready(1);
            if(ended==0 && now-created>TimeUnit.MINUTES.toNanos(10))abort("房间超时关闭");
            Snapshot snapshot=Snapshot.from(code,status,notice+saveNotice,engine).namedPlayers(
                peers[0]==null?"等待蓝方":peers[0].display,peers[1]==null?"等待橙方":peers[1].display).lifecycle(matchId,ranked,outcome,status.equals("COUNTDOWN")?(int)Math.max(1,3-(now-countdown)/1_000_000_000L):0,peers[0]==null?"":peers[0].rank,peers[0]==null?0:peers[0].rating,peers[1]==null?"":peers[1].rank,peers[1]==null?0:peers[1].rating).readiness((peers[0]!=null&&peers[0].rematch?1:0)|(peers[1]!=null&&peers[1].rematch?2:0),(peers[0]!=null&&!disconnected[0]?1:0)|(peers[1]!=null&&!disconnected[1]?2:0));
            snapshot=snapshot.cosmetics(peers[0]==null?ShopCatalog.defaults():peers[0].style,peers[1]==null?ShopCatalog.defaults():peers[1].style);
            for(Peer p:peers) if(p!=null) p.offer(snapshot);
            if(expired()) for(Peer p:peers)if(p!=null)p.close();
        }
        String ready(int seat){return peers[seat]==null?"未加入":peers[seat].ready?"已准备":"未准备";}
    }
    private final class Peer {
        final Socket socket;final DataOutputStream out;final Room room;final int seat;
        final User user;final String display;final String initialMatch;
        final BlockingQueue<Snapshot> snapshots=new ArrayBlockingQueue<>(1);
        String style=ShopCatalog.defaults();
        boolean ready,rematch;String rank="";int rating;Direction direction;
        boolean departing;
        final boolean[] pendingCast=new boolean[3];
        Peer(Socket socket,DataOutputStream out,Room room,int seat,User user,String display){this.socket=socket;this.out=out;this.room=room;this.seat=seat;this.user=user;this.display=display;this.initialMatch=room.matchId;}
        void offer(Snapshot s){snapshots.poll();snapshots.offer(s);}
        void writeLoop(){
            try{while(!socket.isClosed()) {Snapshot s=snapshots.poll(1,TimeUnit.SECONDS);if(s!=null)s.write(out);}}
            catch(IOException e){close();}catch(InterruptedException e){Thread.currentThread().interrupt();}
        }
        void close(){try{socket.close();}catch(IOException ignored){}}
    }
    @Override public synchronized void close() throws IOException {
        if(closed)return;closed=true;listener.close();clock.shutdownNow();
        synchronized(rooms){for(Room room:rooms.values())room.abort("服务器关闭，本局作废");}
        for(Socket s:sockets)try{s.close();}catch(IOException ignored){}
        io.shutdownNow();persistence.shutdown();
        try{if(!persistence.awaitTermination(10,TimeUnit.SECONDS))persistence.shutdownNow();}
        catch(InterruptedException e){persistence.shutdownNow();Thread.currentThread().interrupt();}
    }
    public static void main(String[] args) throws Exception {
        int port=args.length==0?5050:Integer.parseInt(args[0]);
        try(GameServer server=new GameServer(port)){
            Runtime.getRuntime().addShutdownHook(new Thread(()->{try{server.close();}catch(IOException e){System.err.println("Server shutdown failed: "+e.getMessage());}},"server-shutdown"));
            System.out.println("Territory War TCP server listening on "+server.port());server.serve();
        }
    }
}
