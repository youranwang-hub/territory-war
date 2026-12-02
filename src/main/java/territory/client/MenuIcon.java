package territory.client;
import javax.swing.*;import java.awt.*;
final class MenuIcon implements Icon {
 private final boolean settings;MenuIcon(boolean settings){this.settings=settings;}
 public int getIconWidth(){return 20;}public int getIconHeight(){return 20;}
 public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.translate(x,y);g.setColor(UiTheme.INK);g.setStroke(new BasicStroke(1.6f));if(settings){g.drawOval(6,6,8,8);for(int i=0;i<8;i++){g.drawLine(10,1,10,4);g.rotate(Math.PI/4,10,10);}}else{g.drawOval(1,1,18,18);g.setFont(UiTheme.font(Font.BOLD,15));g.drawString("?",6,16);}g.dispose();}
}