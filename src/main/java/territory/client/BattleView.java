package territory.client;

import territory.net.Snapshot;
import territory.core.Position;
import territory.core.SkillType;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Arrays;

/** Snapshot-only presentation. Animation never feeds back into movement or collision. */
final class BattleView extends JPanel {
    private Snapshot snapshot;
    private final BattlePolish polish=new BattlePolish();
    void clearEffects(){polish.clear();feedbackUntil=0;}
    private int seat;
    private static final Color[] COLORS={Color.WHITE,UiTheme.BLUE,UiTheme.ORANGE};
    private final Rectangle[] skillBounds=new Rectangle[4];
    private java.util.function.BiConsumer<Integer,Integer> cast=(owner,slot)->{};
    private final Timer animation=new Timer(16,e->repaint());
    private String feedback="";
    private long feedbackUntil;
    private long finishedAt;
    BattleView(){
        addHierarchyListener(e->{if((e.getChangeFlags()&HierarchyEvent.SHOWING_CHANGED)!=0){if(isShowing())animation.start();else{animation.stop();clearEffects();}}});
        setPreferredSize(new Dimension(1080,800));setBackground(UiTheme.BG);
        addMouseListener(new MouseAdapter(){@Override public void mouseReleased(MouseEvent event){if(snapshot==null||!snapshot.status().equals("RUNNING"))return;for(int i=0;i<4;i++)if(skillBounds[i]!=null&&skillBounds[i].contains(event.getPoint())&&(seat<0||seat==i/2)){cast.accept(i/2,i%2);requestFocusInWindow();}}});
    }
    @Override public void addNotify(){super.addNotify();animation.start();}
    @Override public void removeNotify(){animation.stop();clearEffects();super.removeNotify();}
    void onCast(java.util.function.BiConsumer<Integer,Integer> action){cast=action;}
    Rectangle skillBounds(int owner,int slot){Rectangle r=skillBounds[owner*2+slot];return r==null?null:new Rectangle(r);}
    void show(Snapshot next,int seat){
        Snapshot old=snapshot;this.seat=seat;if(old!=null&&old.status().equals("COUNTDOWN")&&next.status().equals("RUNNING"))cue("GO!");if(next.status().equals("FINISHED")&&(old==null||!old.status().equals("FINISHED")))finishedAt=System.nanoTime();
        if(old!=null&&old.status().equals("RUNNING")&&next.status().equals("RUNNING")){
            if(next.blue().deaths()>old.blue().deaths()||next.orange().deaths()>old.orange().deaths())cue("轨迹中断 · 玩家重生");
            else if(area(next,1)>area(old,1)||area(next,2)>area(old,2))cue("圈地成功");
            else if((next.nodes().size()+next.supplies().size()<old.nodes().size()+old.supplies().size())&&(next.blue().energy()>old.blue().energy()+3||next.orange().energy()>old.orange().energy()+3))cue("能源已拾取");
            else if(casted(old.blue(),next.blue())||casted(old.orange(),next.orange()))cue("技能已释放");
        }
        polish.accept(next,System.nanoTime());snapshot=next;repaint();
    }
    private boolean casted(Snapshot.Pawn old,Snapshot.Pawn next){if(next.haste()>old.haste()+.5)return true;for(int i=0;i<Math.min(old.abilities().size(),next.abilities().size());i++)if(next.abilities().get(i).cooldown()>old.abilities().get(i).cooldown()+.5)return true;return false;}
    private void cue(String text){feedback=text;feedbackUntil=System.nanoTime()+900_000_000L;}
    private static int area(Snapshot s,int owner){int count=0;for(var cell:s.cells())if(cell.owner()==owner)count++;return count;}
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);Arrays.fill(skillBounds,null);if(snapshot==null)return;
        Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);Snapshot s=snapshot;ArenaLayout layout=ArenaLayout.fit(getWidth(),getHeight(),seat<0);
        drawScore(g,s,layout);drawBoard(g,s,layout);drawControls(g,s,layout);
        if(System.nanoTime()<feedbackUntil){g.setFont(UiTheme.font(Font.BOLD,15));g.setColor(DesignTokens.SUCCESS);center(g,feedback,getWidth()/2,layout.top()-6);}
        if(!s.status().equals("RUNNING")){
            Rectangle2D board=layout.board();int w=(int)Math.min(560,board.getWidth()-32),x=(getWidth()-w)/2,y=(int)board.getCenterY()-72;
            if(s.status().equals("FINISHED"))y+=(int)(24*Math.max(0,1-(System.nanoTime()-finishedAt)/250_000_000.0));
            UiTheme.frame(g,x,y,w,s.status().equals("COUNTDOWN")?196:144,Color.WHITE,1);g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,26));
            center(g,switch(s.status()){case "FINISHED"->"本局已结束";case "PAUSED"->"已暂停";case "RECONNECTING"->"正在恢复连接";case "COUNTDOWN"->Integer.toString(s.countdown());default->"等待对手准备";},getWidth()/2,y+46);
            g.setFont(UiTheme.font(Font.PLAIN,14));g.setColor(UiTheme.MUTED);wrap(g,s.message(),x+24,y+80,w-48);if(s.status().equals("COUNTDOWN")){g.setFont(UiTheme.font(Font.PLAIN,13));center(g,s.blueRank()+" "+s.blueRating()+" ELO   VS   "+s.orangeRank()+" "+s.orangeRating()+" ELO",getWidth()/2,y+115);String blue=s.blue().abilities().stream().map(a->SkillType.values()[a.type()].toString()).collect(java.util.stream.Collectors.joining(" / "));String orange=s.orange().abilities().stream().map(a->SkillType.values()[a.type()].toString()).collect(java.util.stream.Collectors.joining(" / "));center(g,"蓝方锁定："+blue,getWidth()/2,y+143);center(g,"橙方锁定："+orange,getWidth()/2,y+168);}if(s.status().equals("FINISHED")){double t=Math.min(1,(System.nanoTime()-finishedAt)/600_000_000.0);g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,18));center(g,"最终领地  "+(int)Math.round(area(s,1)*t)+" : "+(int)Math.round(area(s,2)*t),getWidth()/2,y+126);}
        }g.dispose();
    }
    private void drawScore(Graphics2D g,Snapshot s,ArenaLayout layout){
        Rectangle2D b=layout.board();int x=(int)b.getX(),right=(int)b.getMaxX(),width=(int)b.getWidth();int blue=area(s,1),orange=area(s,2),total=0;for(var c:s.cells())if(!c.obstacle())total++;
        g.setFont(UiTheme.font(Font.BOLD,14));g.setColor(UiTheme.BLUE);g.drawString(shorten(g,s.blueName(),width/3),x,28);g.setColor(UiTheme.ORANGE);String name=shorten(g,s.orangeName(),width/3);g.drawString(name,right-g.getFontMetrics().stringWidth(name),28);
        g.setFont(UiTheme.font(Font.BOLD,32));g.setColor(UiTheme.BLUE);g.drawString(String.format("%.1f%%",polish.value(0,true,System.nanoTime())*100.0/Math.max(1,total)),x,65);g.setColor(UiTheme.ORANGE);String share=String.format("%.1f%%",polish.value(1,true,System.nanoTime())*100.0/Math.max(1,total));g.drawString(share,right-g.getFontMetrics().stringWidth(share),65);
        g.setColor(UiTheme.MUTED);g.setFont(UiTheme.font(Font.PLAIN,13));center(g,"剩余时间",getWidth()/2,26);int seconds=Math.max(0,(int)Math.ceil(s.remaining()));g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,32));center(g,String.format("%02d:%02d",seconds/60,seconds%60),getWidth()/2,65);
        // Neutral land remains visible; neither team is normalized against the other.
        g.setColor(new Color(210,218,230));g.fillRoundRect(x,80,width,8,8,8);g.setColor(UiTheme.BLUE);g.fillRoundRect(x,80,(int)(width*blue/(double)Math.max(1,total)),8,8,8);g.setColor(UiTheme.ORANGE);int ow=(int)(width*orange/(double)Math.max(1,total));g.fillRoundRect(right-ow,80,ow,8,8,8);
    }
    private void drawBoard(Graphics2D g,Snapshot s,ArenaLayout layout){
        Rectangle2D r=layout.board();g.setColor(new Color(15,23,42,18));g.fill(new Rectangle2D.Double(r.getX(),r.getY()+4,r.getWidth(),r.getHeight()));
        Graphics2D board=(Graphics2D)g.create();board.translate(r.getX(),r.getY());board.scale(layout.cell(),layout.cell());board.clip(new Rectangle2D.Double(0,0,60,40));
        board.setColor(Color.WHITE);board.fill(new Rectangle2D.Double(0,0,60,40));
        for(int i=0;i<s.cells().size();i++){
            var c=s.cells().get(i);int x=i%60,y=i/60;
            if(c.obstacle()){board.setColor(new Color(148,163,184));board.fill(new Rectangle2D.Double(x,y,1,1));continue;}
            if(c.owner()!=0){Color team=COLORS[c.owner()];board.setColor(new Color(team.getRed(),team.getGreen(),team.getBlue(),65));board.fill(new Rectangle2D.Double(x,y,1,1));
                board.setStroke(new BasicStroke(.065f));board.setColor(team);
                if(x==0||s.cells().get(i-1).owner()!=c.owner())board.draw(new Line2D.Double(x,y,x,y+1));if(x==59||s.cells().get(i+1).owner()!=c.owner())board.draw(new Line2D.Double(x+1,y,x+1,y+1));
                if(y==0||s.cells().get(i-60).owner()!=c.owner())board.draw(new Line2D.Double(x,y,x+1,y));if(y==39||s.cells().get(i+60).owner()!=c.owner())board.draw(new Line2D.Double(x,y+1,x+1,y+1));
            }
            board.setColor(new Color(226,232,240,115));board.setStroke(new BasicStroke(.02f));board.draw(new Rectangle2D.Double(x,y,1,1));
            if(c.core()!=0){board.setColor(COLORS[c.core()]);board.setStroke(new BasicStroke(.07f));board.draw(new Rectangle2D.Double(x+.22,y+.22,.56,.56));}
        }
        double pulse=(Math.sin(System.nanoTime()/600_000_000.0)+1)/2;
        for(var node:s.nodes()){double x=node.x()+.5,y=node.y()+.5;board.setColor(new Color(234,179,8,(int)(25+pulse*30)));board.fill(new Ellipse2D.Double(x-.85-pulse*.15,y-.85-pulse*.15,1.7+pulse*.3,1.7+pulse*.3));board.setColor(new Color(255,248,211));board.fill(new Ellipse2D.Double(x-.62,y-.62,1.24,1.24));board.setColor(DesignTokens.ENERGY);board.setStroke(new BasicStroke(.1f));board.draw(new Ellipse2D.Double(x-.62,y-.62,1.24,1.24));bolt(board,x,y);int owner=s.cells().get(node.y()*60+node.x()).owner();if(owner>0){board.setColor(COLORS[owner]);board.setStroke(new BasicStroke(.09f));board.draw(new Ellipse2D.Double(x-.8,y-.8,1.6,1.6));}}
        for(Position p:s.supplies()){board.setColor(new Color(245,197,66,55));double radius=.7+pulse*.2;board.draw(new Ellipse2D.Double(p.x()+.5-radius,p.y()+.5-radius,2*radius,2*radius));board.setColor(DesignTokens.ENERGY);board.fill(new Rectangle2D.Double(p.x()+.05,p.y()+.05,.9,.9));board.setColor(Color.WHITE);board.setStroke(new BasicStroke(.13f));board.draw(new Line2D.Double(p.x()+.2,p.y()+.5,p.x()+.8,p.y()+.5));board.draw(new Line2D.Double(p.x()+.5,p.y()+.2,p.x()+.5,p.y()+.8));}
        polish.paint(board,System.nanoTime());pawn(board,s.blue(),1);pawn(board,s.orange(),2);board.dispose();g.setColor(new Color(148,163,184));g.setStroke(new BasicStroke(1.5f));g.draw(r);
    }
    private void bolt(Graphics2D g,double x,double y){Path2D p=new Path2D.Double();p.moveTo(x+.1,y-.45);p.lineTo(x-.3,y+.08);p.lineTo(x-.02,y+.08);p.lineTo(x-.1,y+.45);p.lineTo(x+.3,y-.12);p.lineTo(x+.05,y-.12);p.closePath();g.fill(p);}
    private void pawn(Graphics2D g,Snapshot.Pawn p,int owner){
        Path2D trail=new Path2D.Double();boolean first=true;for(Position q:p.trail()){if(first){trail.moveTo(q.x()+.5,q.y()+.5);first=false;}else trail.lineTo(q.x()+.5,q.y()+.5);}
        g.setColor(new Color(COLORS[owner].getRed(),COLORS[owner].getGreen(),COLORS[owner].getBlue(),45));g.setStroke(new BasicStroke(.44f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(trail);if(p.trailShield()>0){g.setColor(new Color(125,210,255,130));g.setStroke(new BasicStroke(.65f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(trail);}g.setColor(COLORS[owner]);g.setStroke(territory.account.ShopCatalog.slot(owner==1?snapshot.blueStyle():snapshot.orangeStyle(),1).equals("trail_dash")?new BasicStroke(.18f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,10,new float[]{.3f,.16f},0):new BasicStroke(.18f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(trail);
        Graphics2D a=(Graphics2D)g.create();BattlePolish.Motion m=polish.motion[owner-1];long now=System.nanoTime();a.translate(m.x(now)+.5,m.y(now)+.5);if(p.shield()||p.trailShield()>0){a.setColor(new Color(100,150,220,60));a.fill(new Ellipse2D.Double(-.85,-.85,1.7,1.7));}if(p.slow()>0){a.setColor(new Color(165,214,240,130));a.fill(new Ellipse2D.Double(-.8,-.8,1.6,1.6));}
        a.rotate(m.angle(now));if(p.haste()>0){a.setColor(COLORS[owner]);a.setStroke(new BasicStroke(.07f));for(int i=0;i<3;i++)a.draw(new Line2D.Double((i-1)*.3,.7,(i-1)*.3,1.3+i*.2));}String style=owner==1?snapshot.blueStyle():snapshot.orangeStyle();Path2D arrow=CosmeticRenderer.ship(territory.account.ShopCatalog.slot(style,0));a.translate(0,.4);a.setColor(new Color(COLORS[owner].getRed(),COLORS[owner].getGreen(),COLORS[owner].getBlue(),45));a.fill(arrow);a.translate(0,-.4);CosmeticRenderer.paint(a,territory.account.ShopCatalog.slot(style,0),COLORS[owner],now/1e9);a.dispose();
    }
    private void drawControls(Graphics2D g,Snapshot s,ArenaLayout layout){
        int x=(int)layout.board().getX(),w=(int)layout.board().getWidth(),y=layout.bottom()+16;
        if(seat<0){controlRow(g,s.blue(),0,x,y,w,"Q","E","SPACE");controlRow(g,s.orange(),1,x,y+68,w,"U","O","SHIFT");}
        else controlRow(g,seat==0?s.blue():s.orange(),seat,x,y,w,"Q","E","SPACE");
    }
    private void controlRow(Graphics2D g,Snapshot.Pawn p,int owner,int x,int y,int width,String first,String second,String boostKey){
        int energyWidth=(int)(width*.27),cardWidth=(int)(width*.245);g.setColor(UiTheme.MUTED);g.setFont(UiTheme.font(Font.BOLD,14));g.drawString(owner==0?"蓝方能源":"橙方能源",x,y+18);g.setColor(DesignTokens.ENERGY);g.drawString(String.format("%.0f / 100",p.energy()),x+78,y+18);UiTheme.progress(g,x,y+30,energyWidth-20,8,polish.value(owner,false,System.nanoTime())/100,DesignTokens.ENERGY);
        for(int slot=0;slot<Math.min(2,p.abilities().size());slot++){
            var ability=p.abilities().get(slot);SkillType type=SkillType.values()[ability.type()];int cx=x+energyWidth+slot*(cardWidth+8);Rectangle hit=new Rectangle(cx,y,cardWidth,54);skillBounds[owner*2+slot]=hit;
            boolean active=switch(type){case HASTE->p.haste()>0;case SHIELD->p.trailShield()>0;case OVERLOAD->p.overload()>0;default->false;};boolean ready=ability.cooldown()<=0&&p.energy()>=ability.cost();UiTheme.frame(g,cx,y,cardWidth,54,ready?new Color(235,241,255):new Color(230,235,242),0);GameArt.skill(type,24,ready?COLORS[owner+1]:UiTheme.MUTED).paintIcon(this,g,cx+8,y+14);
            g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,14));g.drawString(type.toString(),cx+40,y+21);g.setFont(UiTheme.font(Font.PLAIN,12));g.setColor(UiTheme.MUTED);g.drawString((slot==0?first:second)+" · "+(int)ability.cost()+" 能源",cx+40,y+42);
            if(active){g.setColor(DesignTokens.SUCCESS);g.drawString("激活",cx+cardWidth-36,y+23);}else if(ability.cooldown()>0){g.setColor(new Color(19,28,46,25));g.fillRect(cx,y,(int)(cardWidth*Math.min(1,ability.cooldown()/Math.max(.1,type.cooldown()))),54);g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,16));String cd=(int)Math.ceil(ability.cooldown())+"s";g.drawString(cd,cx+cardWidth-g.getFontMetrics().stringWidth(cd)-8,y+23);}else if(!ready){g.setColor(DesignTokens.DANGER);g.drawString("缺能",cx+cardWidth-36,y+23);}
        }
        int boostX=x+energyWidth+2*(cardWidth+8)+8;g.setFont(UiTheme.font(Font.BOLD,13));g.setColor(p.haste()>0?DesignTokens.SUCCESS:UiTheme.MUTED);String state=p.haste()>0?"加速 "+(int)Math.ceil(p.haste())+"s":p.boostCooldown()>0?"冷却 "+(int)Math.ceil(p.boostCooldown())+"s":"长按加速";g.drawString(boostKey,boostX,y+18);g.drawString(state,boostX,y+40);
    }
    private static String shorten(Graphics2D g,String text,int width){while(text.length()>1&&g.getFontMetrics().stringWidth(text)>width)text=text.substring(0,text.length()-2)+"…";return text;}
    private static void center(Graphics2D g,String text,int x,int y){g.drawString(text,x-g.getFontMetrics().stringWidth(text)/2,y);}
    private static void wrap(Graphics2D g,String text,int x,int y,int width){StringBuilder row=new StringBuilder();int lines=0;for(char c:text.toCharArray()){if(g.getFontMetrics().stringWidth(row.toString()+c)>width){g.drawString(row.toString(),x,y);row.setLength(0);y+=22;if(++lines>=2)return;}row.append(c);}g.drawString(row.toString(),x,y);}
}