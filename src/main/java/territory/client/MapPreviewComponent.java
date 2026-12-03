package territory.client;

import territory.core.*;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Initial battlefield only. Uses the same initialization as play, never advances simulation. */
final class MapPreviewComponent extends JComponent {
    private MapDefinition definition;
    private GameMap terrain;
    private Position blue,orange;
    private Area walls=new Area();
    MapPreviewComponent(){setPreferredSize(new Dimension(420,280));setMinimumSize(new Dimension(180,120));}
    void showMap(MapDefinition value){
        if(java.util.Objects.equals(definition,value))return;
        definition=value;walls=new Area();terrain=null;
        if(value!=null){var initial=new GameEngine(new java.util.Random(0),value);terrain=initial.map();blue=initial.blue().position();orange=initial.orange().position();
            for(Position p:value.obstacles())walls.add(new Area(new Rectangle2D.Double(p.x(),p.y(),1,1)));
        }repaint();
    }
    Rectangle2D battlefield(){
        if(terrain==null)return new Rectangle2D.Double();
        double cell=Math.max(0,Math.min((getWidth()-16.0)/terrain.width(),(getHeight()-16.0)/terrain.height()));
        return new Rectangle2D.Double((getWidth()-terrain.width()*cell)/2,(getHeight()-terrain.height()*cell)/2,terrain.width()*cell,terrain.height()*cell);
    }
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);
        if(terrain==null){g.setColor(UiTheme.MUTED);g.setFont(UiTheme.font(Font.PLAIN,14));g.drawString("等待服务端确认战场",16,30);g.dispose();return;}
        Rectangle2D frame=battlefield();double cell=frame.getWidth()/terrain.width();if(cell<=0){g.dispose();return;}
        g.translate(frame.getX(),frame.getY());g.scale(cell,cell);
        g.setColor(Color.decode("#E8EDF4"));g.fill(new Rectangle2D.Double(0,0,terrain.width(),terrain.height()));
        g.setColor(Color.decode("#D2DBE8"));g.setStroke(new BasicStroke((float)(.55/cell)));
        for(int x=1;x<terrain.width();x++)g.draw(new Line2D.Double(x,0,x,terrain.height()));
        for(int y=1;y<terrain.height();y++)g.draw(new Line2D.Double(0,y,terrain.width(),y));
        for(Position p:terrain.cells()){Owner owner=terrain.ownerAt(p);if(owner!=Owner.NONE){Color c=owner==Owner.BLUE?UiTheme.BLUE:UiTheme.ORANGE;g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),55));g.fill(new Rectangle2D.Double(p.x(),p.y(),1,1));}}
        g.setColor(Color.decode("#74859B"));g.fill(walls);g.setColor(new Color(255,255,255,100));g.setStroke(new BasicStroke((float)(.8/cell)));
        for(Position p:definition.obstacles())if(p.y()==0||terrain.passable(new Position(p.x(),p.y()-1)))g.draw(new Line2D.Double(p.x(),p.y()+.08,p.x()+1,p.y()+.08));
        for(int side=0;side<2;side++){Position p=side==0?blue:orange;Color c=side==0?UiTheme.BLUE:UiTheme.ORANGE;
            g.setColor(c);g.setStroke(new BasicStroke((float)(1.2/cell)));g.draw(new Rectangle2D.Double(p.x()-2,p.y()-2,5,5));
            Graphics2D ship=(Graphics2D)g.create();ship.translate(p.x()+.5,p.y()+.5);ship.rotate(side==0?Math.PI/2:-Math.PI/2);ship.scale(2,2);CosmeticRenderer.paint(ship,"ship_pioneer",c);ship.dispose();
        }
        for(var node:definition.nodes()){
            double x=node.position().x()+.5,y=node.position().y()+.5,r=(node.yield()==2?6.5:5.2)/cell;
            g.setColor(node.yield()==2?DesignTokens.ENERGY:new Color(255,239,186));g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
            g.setColor(new Color(186,135,24));g.setStroke(new BasicStroke((float)(1/cell)));g.draw(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
            Path2D bolt=new Path2D.Double();bolt.moveTo(x+.15*r,y-.8*r);bolt.lineTo(x-.6*r,y+.05*r);bolt.lineTo(x-.05*r,y+.05*r);bolt.lineTo(x-.2*r,y+.8*r);bolt.lineTo(x+.65*r,y-.15*r);bolt.lineTo(x+.05*r,y-.15*r);bolt.closePath();g.fill(bolt);
            if(node.yield()==2){g.setStroke(new BasicStroke((float)(1/cell)));g.draw(new Ellipse2D.Double(x-r-2/cell,y-r-2/cell,2*r+4/cell,2*r+4/cell));}
        }
        g.setColor(new Color(146,162,184));g.setStroke(new BasicStroke((float)(1/cell)));g.draw(new Rectangle2D.Double(0,0,terrain.width(),terrain.height()));g.dispose();
    }
}
