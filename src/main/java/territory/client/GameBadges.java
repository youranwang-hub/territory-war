package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import territory.account.Achievement;
import territory.account.Rating;

/** Honor graphics share a vector silhouette but use six distinct achievement symbols. */
final class GameBadges {
    static Icon avatar(int size){return new Icon(){public int getIconWidth(){return size;}public int getIconHeight(){return size;}public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(UiTheme.INK);g.fillOval(x,y,size,size);GameArt.arrow(g,x+size/2.0,y+size/2.0,size*.55,Color.WHITE,0);g.dispose();}};}
    static Icon achievement(Achievement achievement,int size,boolean unlocked){return new Icon(){
        public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.translate(x,y);g.scale(size/100.0,size/100.0);
            Color[] colors={UiTheme.BLUE,DesignTokens.ENERGY,new Color(85,116,150),UiTheme.ORANGE,new Color(132,85,247),new Color(30,158,150)};Color color=unlocked?colors[achievement.ordinal()]:new Color(148,163,184);
            Path2D hex=new Path2D.Double();for(int i=0;i<6;i++){double angle=Math.PI/3*i-Math.PI/2;double xx=50+43*Math.cos(angle),yy=48+43*Math.sin(angle);if(i==0)hex.moveTo(xx,yy);else hex.lineTo(xx,yy);}hex.closePath();g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),25));g.fill(hex);g.setColor(color);g.setStroke(new BasicStroke(2.5f));g.draw(hex);g.translate(0,-2);
            switch(achievement){
                case FIRST_MATCH->GameArt.arrow(g,50,50,42,color,0);
                case FIRST_WIN->{g.fillRoundRect(32,28,36,30,8,8);g.setStroke(new BasicStroke(4));g.drawArc(22,28,24,24,90,180);g.drawArc(54,28,24,24,-90,180);g.fillRect(47,55,6,14);g.fillRect(36,69,28,5);}
                case VETERAN->{for(int i=0;i<3;i++){Path2D v=new Path2D.Double();v.moveTo(29,29+i*14);v.lineTo(50,40+i*14);v.lineTo(71,29+i*14);v.lineTo(71,37+i*14);v.lineTo(50,48+i*14);v.lineTo(29,37+i*14);v.closePath();g.fill(v);}}
                case CONQUEROR->{for(int row=0;row<3;row++)for(int col=0;col<3;col++)g.fillRoundRect(27+col*16,27+row*16,13,13,2,2);}
                case CUTTER->{g.setStroke(new BasicStroke(3));g.drawOval(27,27,46,46);g.fillOval(43,43,14,14);g.drawLine(50,19,50,34);g.drawLine(50,66,50,81);g.drawLine(19,50,34,50);g.drawLine(66,50,81,50);}
                case TACTICIAN->{Path2D bolt=new Path2D.Double();bolt.moveTo(57,21);bolt.lineTo(30,55);bolt.lineTo(49,55);bolt.lineTo(42,79);bolt.lineTo(72,42);bolt.lineTo(53,42);bolt.closePath();g.fill(bolt);}
            }
            if(!unlocked){g.setColor(UiTheme.MUTED);g.fillOval(72,72,22,22);g.setColor(Color.WHITE);g.setStroke(new BasicStroke(1.8f));g.drawArc(78,76,9,10,0,180);g.fillRect(77,81,12,9);}g.dispose();}
    };}
    static Icon rank(String rank,int size){return new Icon(){
        public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.translate(x,y);g.scale(size/100.0,size/100.0);Color color=switch(rank){case "青铜"->new Color(180,125,83);case "白银"->new Color(155,176,200);case "黄金"->DesignTokens.ENERGY;case "铂金"->new Color(77,188,170);case "钻石"->new Color(108,165,246);case "王者"->new Color(184,116,244);default->UiTheme.MUTED;};Path2D shield=new Path2D.Double();shield.moveTo(50,5);shield.lineTo(88,27);shield.lineTo(80,75);shield.lineTo(50,95);shield.lineTo(20,75);shield.lineTo(12,27);shield.closePath();g.setColor(color.darker());g.fill(shield);g.setStroke(new BasicStroke(3));g.setColor(color);g.draw(shield);GameArt.arrow(g,50,51,40,color,0);g.dispose();}
    };}
    static int nextThreshold(int rating){String rank=Rating.rank(rating);if(rank.equals("王者"))return -1;int next=rating;while(Rating.rank(next).equals(rank)&&next<10000)next++;return next;}
    static int lowerThreshold(int rating){String rank=Rating.rank(rating);int lower=rating;while(lower>0&&Rating.rank(lower-1).equals(rank))lower--;return lower;}
}
