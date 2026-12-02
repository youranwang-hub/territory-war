package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import territory.core.SkillType;

/** Original code-drawn key art and symbols; no raster size or external asset dependency. */
final class GameArt extends JPanel {
    private final boolean copy;private final boolean dark;
    GameArt(){this(true);}
    GameArt(boolean copy){this(copy,false);}
    GameArt(boolean copy,boolean dark){this.copy=copy;this.dark=dark;setPreferredSize(new Dimension(440,320));setMinimumSize(new Dimension(240,240));setOpaque(false);}
    @Override protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();quality(g);int w=getWidth(),h=getHeight();
        if(copy){g.setColor(new Color(231,237,255));g.fillRoundRect(0,0,w,h,20,20);g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,32));g.drawString("TERRITORY WAR",32,64);g.setFont(UiTheme.font(Font.PLAIN,18));g.drawString("画出你的疆界。",32,104);}
        double scale=Math.min(w/430.0,(h-(copy?140:0))/320.0);g.translate(w*.5,copy?h*.62:h*.46);g.scale(scale,scale);
        for(int y=-5;y<=5;y++)for(int x=-6;x<=6;x++){
            if((x+3)*(x+3)+(y+1)*(y+1)>=20&&(x-3)*(x-3)+(y-1)*(y-1)>=19)continue;
            int px=(x-y)*17,py=(x+y)*9;Path2D tile=new Path2D.Double();tile.moveTo(px,py);tile.lineTo(px+17,py+9);tile.lineTo(px,py+18);tile.lineTo(px-17,py+9);tile.closePath();g.setColor(x+y<0?(dark?new Color(112,148,255):UiTheme.BLUE):UiTheme.ORANGE);g.fill(tile);g.setColor(new Color(255,255,255,200));g.setStroke(new BasicStroke(.8f));g.draw(tile);
        }
        g.setColor(dark?Color.WHITE:UiTheme.BLUE);g.setStroke(new BasicStroke(3,BasicStroke.CAP_BUTT,BasicStroke.JOIN_ROUND,10,new float[]{8,7},0));Path2D path=new Path2D.Double();path.moveTo(-100,112);path.lineTo(0,166);path.lineTo(112,112);path.lineTo(160,140);g.draw(path);arrow(g,160,140,24,dark?Color.WHITE:UiTheme.BLUE,2.1);g.dispose();
    }
    static void quality(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);}
    static void arrow(Graphics2D g,double x,double y,double size,Color color,double rotation){
        Graphics2D a=(Graphics2D)g.create();a.translate(x,y);a.rotate(rotation);a.scale(size,size);
        Path2D shape=new Path2D.Double();shape.moveTo(0,-.65);shape.lineTo(.5,.5);shape.lineTo(0,.25);shape.lineTo(-.5,.5);shape.closePath();
        a.setColor(new Color(0,0,0,40));a.translate(0,.15);a.fill(shape);a.translate(0,-.15);a.setColor(color);a.fill(shape);a.dispose();
    }
    static Icon skill(SkillType type,int size,Color color){return new Icon(){
        public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();quality(g);g.translate(x,y);g.scale(size/40.0,size/40.0);g.setColor(color);g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(type){
                case HASTE->{g.drawPolyline(new int[]{8,19,8},new int[]{9,20,31},3);g.drawPolyline(new int[]{21,32,21},new int[]{9,20,31},3);}
                case SHIELD->{Path2D p=new Path2D.Double();p.moveTo(20,5);p.lineTo(32,11);p.lineTo(30,25);p.quadTo(25,32,20,35);p.quadTo(15,32,10,25);p.lineTo(8,11);p.closePath();g.draw(p);g.drawLine(20,13,20,25);}
                case FROST->{for(int i=0;i<3;i++){g.drawLine(20,5,20,35);g.drawLine(15,9,20,14);g.drawLine(25,9,20,14);g.rotate(Math.PI/3,20,20);}}
                case RETREAT->{g.drawArc(8,8,25,25,-60,285);g.drawPolyline(new int[]{5,8,17},new int[]{8,18,16},3);g.drawLine(18,20,26,20);}
                case OVERLOAD->{Path2D p=new Path2D.Double();p.moveTo(23,4);p.lineTo(10,23);p.lineTo(20,23);p.lineTo(17,36);p.lineTo(31,16);p.lineTo(21,16);p.closePath();g.draw(p);}
            }g.dispose();}
    };}
}
