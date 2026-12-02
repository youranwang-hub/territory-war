package territory.client;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import territory.analysis.MatchReport;

/** Device-resolution vectors: plot labels and grid cells are never raster-upscaled. */
final class GameChartPanel extends JPanel {
 private MatchReport report;private final boolean heat;
 GameChartPanel(boolean heat){this.heat=heat;setBackground(Color.WHITE);}
 void showReport(MatchReport r){report=r;repaint();}
 protected void paintComponent(Graphics graphics){super.paintComponent(graphics);if(report==null)return;Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);if(heat)heat(g);else trend(g);g.dispose();}
 private void trend(Graphics2D g){int left=64,right=getWidth()-32,top=48,bottom=getHeight()-48;g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,16));g.drawString("领地占比趋势",24,28);var samples=report.analysis().samples();int peak=samples.stream().mapToInt(s->Math.max(s.blueArea(),s.orangeArea())).max().orElse(0);double max=Math.max(10,Math.ceil(peak*100.0/report.analysis().playable()/10)*10),time=Math.max(1,report.duration());g.setFont(UiTheme.font(Font.PLAIN,13));
  for(int i=0;i<5;i++){int y=bottom-(bottom-top)*i/4;g.setColor(UiTheme.LINE);g.drawLine(left,y,right,y);g.setColor(UiTheme.MUTED);g.drawString(String.format("%.0f%%",max*i/4),16,y+5);}for(int i=0;i<7;i++){int x=left+(right-left)*i/6;g.drawString(String.format(time<10?"%.1fs":"%.0fs",time*i/6),x-12,bottom+28);}
  for(int team=0;team<2;team++){g.setColor(team==0?UiTheme.BLUE:UiTheme.ORANGE);g.setStroke(new BasicStroke(2.5f));Path2D path=new Path2D.Double();boolean first=true;for(var sample:samples){double x=left+(right-left)*sample.time()/time,y=bottom-(bottom-top)*(team==0?sample.blueArea():sample.orangeArea())*100.0/report.analysis().playable()/max;if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);}g.draw(path);g.fillRect(right-240+team*120,20,12,4);g.drawString(team==0?"蓝方":"橙方",right-220+team*120,28);}if(samples.isEmpty()){g.setColor(UiTheme.MUTED);g.drawString("该对局暂无趋势采样",left+24,top+32);}
 }
 private void heat(Graphics2D g){var a=report.analysis();int max=Math.max(a.blueHeat().stream().mapToInt(Integer::intValue).max().orElse(0),a.orangeHeat().stream().mapToInt(Integer::intValue).max().orElse(0));double half=getWidth()/2.0;
  for(int team=0;team<2;team++){Color color=team==0?UiTheme.BLUE:UiTheme.ORANGE;var counts=team==0?a.blueHeat():a.orangeHeat();double cell=Math.max(.1,Math.min((half-48)/a.width(),(getHeight()-112.0)/a.height())),x0=half*team+(half-cell*a.width())/2,y0=48;g.setColor(UiTheme.INK);g.setFont(UiTheme.font(Font.BOLD,15));g.drawString((team==0?"蓝方":"橙方")+" · 移动热力",(int)(half*team+24),28);
   for(int y=0;y<a.height();y++)for(int x=0;x<a.width();x++){int count=counts.get(y*a.width()+x);float intensity=max==0?0:(float)(Math.log1p(count)/Math.log1p(max));g.setColor(DesignTokens.blend(Color.WHITE,color,intensity));g.fill(new Rectangle2D.Double(x0+x*cell,y0+y*cell,cell+.05,cell+.05));}g.setColor(UiTheme.LINE);g.draw(new Rectangle2D.Double(x0,y0,cell*a.width(),cell*a.height()));int legendY=getHeight()-40,start=(int)(half*team+24),width=(int)half-64;for(int i=0;i<width;i++){g.setColor(DesignTokens.blend(Color.WHITE,color,i/(float)Math.max(1,width-1)));g.drawLine(start+i,legendY,start+i,legendY+8);}g.setFont(UiTheme.font(Font.PLAIN,12));g.setColor(UiTheme.MUTED);g.drawString("0 次",start,legendY+28);String text=max+" 次 / 共同对数色阶";g.drawString(text,start+width-g.getFontMetrics().stringWidth(text),legendY+28);
  }
 }
}