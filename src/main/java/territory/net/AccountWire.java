package territory.net;

import territory.account.AccountData.*;
import java.io.*;
import java.util.*;

/** Explicit bounded encoding for account data; never sends password material. */
final class AccountWire {
    private AccountWire(){}
    static void write(DataOutputStream out,Dashboard data)throws IOException{
        Profile p=data.profile();out.writeUTF(p.username());out.writeInt(p.rating());out.writeUTF(p.rank());out.writeInt(p.matches());out.writeInt(p.wins());out.writeInt(p.draws());out.writeInt(p.kills());out.writeInt(p.casts());out.writeUTF(p.title());
        out.writeInt(p.achievements().size());for(String a:p.achievements())out.writeUTF(a);
        out.writeLong(p.coins());out.writeLong(p.totalExp());
        out.writeInt(data.history().size());
        for(History h:data.history()){
            out.writeUTF(h.id());out.writeUTF(h.endedAt());out.writeUTF(h.opponent());out.writeUTF(h.mode());out.writeUTF(h.result());out.writeInt(h.area());out.writeInt(h.enemyArea());out.writeInt(h.kills());out.writeInt(h.deaths());out.writeInt(h.casts());out.writeInt(h.ratingDelta());out.writeUTF(h.reason());var reward=h.reward();out.writeLong(reward.coins());out.writeLong(reward.exp());out.writeInt(reward.beforeLevel());out.writeInt(reward.afterLevel());out.writeUTF(reward.code());
        }
        out.writeInt(data.leaderboard().size());for(Leader l:data.leaderboard()){
            out.writeInt(l.position());out.writeUTF(l.username());out.writeInt(l.rating());out.writeUTF(l.rank());out.writeInt(l.matches());out.writeInt(l.wins());out.writeUTF(l.title());
        }
        writeShop(out,data.shop());
    }
    static void writeShop(DataOutputStream out,ShopState shop)throws IOException{out.writeInt(shop.catalog().size());for(var i:shop.catalog()){out.writeUTF(i.id());out.writeUTF(i.category());out.writeUTF(i.name());out.writeInt(i.price());}out.writeInt(shop.owned().size());for(String id:shop.owned())out.writeUTF(id);out.writeUTF(shop.equipped());}
    private static ShopState readShop(DataInputStream in)throws IOException{int count=size(in,128);var catalog=new ArrayList<territory.account.ShopCatalog.Item>();for(int i=0;i<count;i++){String id=in.readUTF(),category=in.readUTF(),name=in.readUTF();int price=in.readInt();if(price<0||price>1000000)throw new IOException("Invalid price");catalog.add(new territory.account.ShopCatalog.Item(id,category,name,price));}count=size(in,128);var owned=new ArrayList<String>();for(int i=0;i<count;i++)owned.add(in.readUTF());return new ShopState(catalog,owned,in.readUTF());}
    private static long amount(DataInputStream in)throws IOException{long n=in.readLong();if(n<0||n>9000000000000000L)throw new IOException("Invalid economy amount");return n;}
    private static int size(DataInputStream in,int max)throws IOException{int size=in.readInt();if(size<0||size>max)throw new IOException("Invalid list size");return size;}
    static Dashboard read(DataInputStream in)throws IOException{
        String username=in.readUTF();int rating=in.readInt();String rank=in.readUTF();int matches=in.readInt(),wins=in.readInt(),draws=in.readInt(),kills=in.readInt(),casts=in.readInt();String title=in.readUTF();
        List<String> achievements=new ArrayList<>();int count=size(in,32);for(int i=0;i<count;i++)achievements.add(in.readUTF());
        Profile profile=new Profile(username,rating,rank,matches,wins,draws,kills,casts,title,List.copyOf(achievements),amount(in),amount(in));
        List<History> history=new ArrayList<>();count=size(in,50);
        for(int i=0;i<count;i++)history.add(new History(in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readInt(),in.readInt(),in.readInt(),in.readInt(),in.readInt(),in.readInt(),in.readUTF(),new Reward(amount(in),amount(in),in.readInt(),in.readInt(),in.readUTF())));
        List<Leader> leaders=new ArrayList<>();count=size(in,50);
        for(int i=0;i<count;i++)leaders.add(new Leader(in.readInt(),in.readUTF(),in.readInt(),in.readUTF(),in.readInt(),in.readInt(),in.readUTF()));
        return new Dashboard(profile,List.copyOf(history),List.copyOf(leaders),readShop(in));
    }
}
