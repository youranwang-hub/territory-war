package territory.client;
import java.awt.*;import java.awt.geom.*;
final class CosmeticRenderer {
 private CosmeticRenderer(){}
 static Path2D ship(String id){double[][] points=switch(id){
 case "ship_blade"->new double[][]{{0,-.72},{.18,-.18},{.64,.48},{.24,.35},{0,.12},{-.24,.35},{-.64,.48},{-.18,-.18}};
 case "ship_ghost"->new double[][]{{0,-.7},{.5,.15},{.35,.55},{0,.25},{-.35,.55},{-.5,.15}};
 case "ship_flame"->new double[][]{{0,-.7},{.25,-.1},{.58,.5},{.15,.32},{0,.65},{-.15,.32},{-.58,.5},{-.25,-.1}};
 case "ship_aurora"->new double[][]{{0,-.7},{.2,-.2},{.55,.55},{.15,.43},{0,.1},{-.15,.43},{-.55,.55},{-.2,-.2}};
 case "ship_lord"->new double[][]{{0,-.72},{.25,-.25},{.6,-.1},{.42,.2},{.6,.6},{0,.35},{-.6,.6},{-.42,.2},{-.6,-.1},{-.25,-.25}};
 default->new double[][]{{0,-.7},{.55,.5},{0,.25},{-.55,.5}};};Path2D p=new Path2D.Double();p.moveTo(points[0][0],points[0][1]);for(int i=1;i<points.length;i++)p.lineTo(points[i][0],points[i][1]);p.closePath();return p;}
 static void paint(Graphics2D g,String id,Color color){paint(g,id,color,0);}
 static void paint(Graphics2D g,String id,Color color,double time){
 if(id.equals("ship_ghost")){g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),45));for(int i=1;i<=2;i++){Graphics2D echo=(Graphics2D)g.create();echo.translate(0,i*.18);echo.fill(ship(id));echo.dispose();}}
 if(id.equals("ship_flame")){g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),150));for(int i=-1;i<=1;i++){double y=.5+(.22+.07*Math.sin(time*8+i));Path2D flame=new Path2D.Double();flame.moveTo(i*.25-.12,.35);flame.lineTo(i*.25,y);flame.lineTo(i*.25+.12,.35);g.fill(flame);}}
 if(id.equals("ship_aurora")){g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),90));g.setStroke(new BasicStroke(.055f));for(int i=-1;i<=1;i++)g.draw(new Line2D.Double(i*.22,.35,i*.28,.8+.08*Math.sin(time*4+i)));}
 Shape s=ship(id);g.setStroke(new BasicStroke(.16f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(Color.WHITE);g.draw(s);g.setColor(color);g.fill(s);if(id.equals("ship_ghost")||id.equals("ship_lord")){g.setColor(new Color(255,255,255,180));g.setStroke(new BasicStroke(.06f));g.draw(new Line2D.Double(0,-.35,0,.2));if(id.equals("ship_lord")){g.draw(new Line2D.Double(-.36,.2,0,-.35));g.draw(new Line2D.Double(.36,.2,0,-.35));g.fill(new Ellipse2D.Double(-.07,-.14,.14,.14));}}}
}
