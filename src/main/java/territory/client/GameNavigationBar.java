package territory.client;
import javax.swing.*;
import java.awt.*;
import java.util.List;
final class GameNavigationBar extends JPanel {
 private final JPanel navigation;private List<JButton> links=List.of();private final JButton more=new JButton("更多");
 GameNavigationBar(JPanel navigation){super(new BorderLayout(16,0));this.navigation=navigation;setOpaque(false);setBorder(BorderFactory.createEmptyBorder(0,0,16,0));add(navigation,BorderLayout.CENTER);more.putClientProperty("navigation",true);more.addActionListener(e->{JPopupMenu popup=new JPopupMenu();for(int i=3;i<links.size();i++){JButton b=links.get(i);JMenuItem item=new JMenuItem(b.getText());item.setEnabled(b.isEnabled());item.addActionListener(event->b.doClick(0));popup.add(item);}popup.show(more,0,more.getHeight());});}
 void links(List<JButton> links){this.links=links;navigation.add(more);}
 @Override public void doLayout(){var layout=(BorderLayout)getLayout();Component west=layout.getLayoutComponent(BorderLayout.WEST),east=layout.getLayoutComponent(BorderLayout.EAST);int nav=links.stream().mapToInt(b->b.getPreferredSize().width+8).sum();int required=(west==null?0:west.getPreferredSize().width)+(east==null?0:east.getPreferredSize().width)+nav+48;boolean compact=getWidth()<Math.max(1040,required);for(int i=0;i<links.size();i++)links.get(i).setVisible(!compact||i<3);more.setVisible(compact);super.doLayout();}
}