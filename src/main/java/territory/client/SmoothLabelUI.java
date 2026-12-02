package territory.client;
import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicLabelUI;
import java.awt.*;
/** Apply the same direct-to-device glyph rendering to Swing/HTML labels as the arena. */
public final class SmoothLabelUI extends BasicLabelUI {
    public static ComponentUI createUI(JComponent c){return new SmoothLabelUI();}
    @Override public void paint(Graphics graphics,JComponent c){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);super.paint(g,c);g.dispose();}
}
