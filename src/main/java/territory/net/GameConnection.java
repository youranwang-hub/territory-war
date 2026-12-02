package territory.net;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Background socket transport. UI callbacks must marshal themselves onto the EDT. */
public final class GameConnection implements AutoCloseable {
    private final Socket socket=new Socket();
    private final DataInputStream input;
    private final DataOutputStream output;
    private final BlockingQueue<String> commands=new ArrayBlockingQueue<>(32);
    private final AtomicBoolean closed=new AtomicBoolean();
    private final AtomicBoolean leaving=new AtomicBoolean();
    private final ScheduledExecutorService sender=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"tcp-send");t.setDaemon(true);return t;});
    private final String room;private final int seat;
    private Consumer<String> disconnected=s->{};
    private long lastPing;
    private volatile String matchId="";
    public GameConnection(String host,int port,String request,String token) throws IOException {
        try {
            socket.connect(new InetSocketAddress(host,port),3000);socket.setSoTimeout(10000);socket.setTcpNoDelay(true);
            input=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            output=new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            output.writeUTF(GameServer.VERSION);output.writeUTF(request);output.writeUTF(token);output.flush();
            String reply=input.readUTF();if(!reply.equals("OK"))throw new IOException(reply);
            room=input.readUTF();seat=input.readInt();if(seat<0||seat>1)throw new IOException("Invalid seat");
        } catch(IOException|RuntimeException e){try{socket.close();}catch(IOException ignored){}sender.shutdownNow();throw e;}
    }
    public String room(){return room;}
    public int seat(){return seat;}
    public void send(String command){if(!matchId.isEmpty()&&!command.equals("LEAVE")&&!command.equals("PING"))command="ROUND "+matchId+" "+command;if(!closed.get() && !commands.offer(command))fail("发送队列已满，请重新连接");}
    public void start(Consumer<Snapshot> received,Consumer<String> disconnected) {
        this.disconnected=disconnected;
        Thread reader=new Thread(()->{
            try{while(!closed.get()){Snapshot s=Snapshot.read(input);matchId=s.matchId();received.accept(s);}}
            catch(IOException e){fail("连接断开："+e.getMessage());}
        },"tcp-read");reader.setDaemon(true);reader.start();
        sender.scheduleAtFixedRate(()->{
            try {
                synchronized(output){String command;while((command=commands.poll())!=null)output.writeUTF(command);
                    if(System.nanoTime()-lastPing>2_000_000_000L){output.writeUTF("PING");lastPing=System.nanoTime();}output.flush();}
            }catch(IOException e){fail("发送失败："+e.getMessage());}
        },0,25,TimeUnit.MILLISECONDS);
    }
    private void fail(String reason){if(closed.compareAndSet(false,true)){
        try{socket.close();}catch(IOException ignored){}sender.shutdownNow();disconnected.accept(reason);
    }}
    void simulateLinkLoss(){fail("测试链路中断");}
    @Override public void close(){
        if(closed.get()||!leaving.compareAndSet(false,true))return;
        try{sender.execute(()->{try{synchronized(output){output.writeUTF("LEAVE");output.flush();}}catch(IOException ignored){}finally{fail("已断开连接");}});}
        catch(RejectedExecutionException e){fail("已断开连接");}
    }
}
