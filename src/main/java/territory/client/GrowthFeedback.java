package territory.client;

import territory.account.AccountData.*;
import territory.account.Achievement;
import javax.swing.*;
import java.awt.*;
import java.util.*;

/** Authoritative dashboard deltas only. First login establishes a silent baseline. */
final class GrowthFeedback {
    record Notice(String text,Icon badge){}
    private final Map<String,Profile> profiles=new HashMap<>();
    private final Set<String> seenMatches=new HashSet<>();
    private final ArrayDeque<Notice> queue=new ArrayDeque<>();
    private final javax.swing.Timer timer;
    private long started;
    GrowthFeedback(Runnable repaint){timer=new javax.swing.Timer(16,e->{if(System.nanoTime()-started>2_800_000_000L){queue.poll();started=System.nanoTime();}if(queue.isEmpty())((javax.swing.Timer)e.getSource()).stop();repaint.run();});}
    void observe(Dashboard d){
        Profile p=d.profile(),old=profiles.put(p.username(),p);
        if(old!=null){
            if(p.level()>old.level())add(new Notice("等级提升 · Lv."+p.level()+(p.level()/5>old.level()/5?" · 达成等级里程碑":""),GameBadges.avatar(48)));
            if(p.rating()>old.rating()&&!p.rank().equals(old.rank()))add(new Notice("段位晋升 · "+p.rank(),GameBadges.rank(p.rank(),48)));
            for(String id:p.achievements())if(!old.achievements().contains(id))try{Achievement a=Achievement.valueOf(id);add(new Notice("成就解锁 · "+a.title(),GameBadges.achievement(a,48,true)));}catch(IllegalArgumentException ignored){}
            for(History h:d.history())if(!seenMatches.contains(p.username()+":"+h.id())){add(new Notice("对局结算 · "+h.result()+" · Elo "+(h.ratingDelta()>=0?"+":"")+h.ratingDelta(),null));break;}
        }
        for(History h:d.history())seenMatches.add(p.username()+":"+h.id());
    }
    private void add(Notice notice){if(queue.size()<12)queue.add(notice);if(!timer.isRunning()){started=System.nanoTime();timer.start();}}
    int pending(){return queue.size();}
    void clear(){queue.clear();profiles.clear();seenMatches.clear();timer.stop();}
    void paint(Graphics2D graphics,int width,int height){
        Notice n=queue.peek();if(n==null)return;Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);
        int w=Math.min(480,width-32),x=(width-w)/2;double t=(System.nanoTime()-started)/1e9;int y=height-96+(int)(16*Math.max(0,1-t/.2));
        g.setColor(UiTheme.INK);g.fillRoundRect(x,y,w,72,8,8);if(n.badge()!=null)n.badge().paintIcon(null,g,x+12,y+12);
        g.setColor(Color.WHITE);g.setFont(UiTheme.font(Font.BOLD,16));g.drawString(n.text(),x+(n.badge()==null?20:76),y+43);g.dispose();
    }
}
