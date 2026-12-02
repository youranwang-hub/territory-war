package territory.client;
import javax.swing.*;
import java.awt.*;
final class BrandIcon implements Icon {
 static java.util.List<Image> windowIcons(){java.util.List<Image> icons=new java.util.ArrayList<>();for(int size:new int[]{32,64,128}){var image=new java.awt.image.BufferedImage(size,size,java.awt.image.BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.scale(size/36.0,size/36.0);new BrandIcon().paintIcon(null,g,0,0);g.dispose();icons.add(image);}return icons;}
 public int getIconWidth(){return 36;} public int getIconHeight(){return 36;}
 public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(UiTheme.BLUE);g.fillRect(x+2,y+2,20,20);g.setColor(UiTheme.ORANGE);g.fillRect(x+16,y+16,18,18);g.dispose();}
}