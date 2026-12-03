package territory.net;

import territory.account.AccountData.*;
import java.io.*;
import java.net.*;
import territory.analysis.*;

/** One bounded request per connection; callers run this outside the Swing EDT. */
public final class AccountClient {
    private final String host;private final int port;
    public record Login(String username,String token){}
    public AccountClient(String host,int port){this.host=host;this.port=port;}
    @FunctionalInterface private interface Writer{void write(DataOutputStream out)throws IOException;}
    @FunctionalInterface private interface Reader<T>{T read(DataInputStream in)throws IOException;}
    private <T>T request(String command,Writer writer,Reader<T> reader)throws IOException{
        try(Socket socket=new Socket()){
            socket.connect(new InetSocketAddress(host,port),3000);socket.setSoTimeout(15000);
            DataOutputStream out=new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            DataInputStream in=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out.writeUTF(GameServer.VERSION);out.writeUTF(command);writer.write(out);out.flush();
            String reply=in.readUTF();if(!reply.equals("OK"))throw new IOException(reply);
            return reader.read(in);
        }
    }
    public void purchase(String token,String item,String id)throws IOException{request("BUY",out->{out.writeUTF(token);out.writeUTF(item);out.writeUTF(id);},in->null);}
    public void equip(String token,String category,String item)throws IOException{request("EQUIP",out->{out.writeUTF(token);out.writeUTF(category);out.writeUTF(item);},in->null);}
    public void register(String username,char[] password)throws IOException{
        request("REGISTER",out->{out.writeUTF(username);out.writeUTF(new String(password));},in->null);
    }
    public Login login(String username,char[] password)throws IOException{
        return request("LOGIN",out->{out.writeUTF(username);out.writeUTF(new String(password));},in->new Login(in.readUTF(),in.readUTF()));
    }
    public Dashboard dashboard(String token)throws IOException{return request("DASHBOARD",out->out.writeUTF(token),AccountWire::read);}
    public MatchReport report(String token,String id)throws IOException{return request("REPORT",out->{out.writeUTF(token);out.writeUTF(id);},ReportWire::read);}
    public void selectTitle(String token,String code)throws IOException{request("TITLE",out->{out.writeUTF(token);out.writeUTF(code);},in->null);}
    public void logout(String token)throws IOException{request("LOGOUT",out->out.writeUTF(token),in->null);}
}
