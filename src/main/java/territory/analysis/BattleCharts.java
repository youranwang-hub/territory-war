package territory.analysis;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;

/** The same Graphics2D plots are used in the client and exported reports. */
public final class BattleCharts {
    public static final Color BLUE=new Color(42,119,220),ORANGE=new Color(231,132,47);
    private BattleCharts(){}
    private static Graphics2D graphics(BufferedImage image){
        Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);g.fillRect(0,0,image.getWidth(),image.getHeight());g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,14));return g;
    }
    public static BufferedImage trend(MatchReport report,int width,int height){
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=graphics(image);
        int left=65,top=48,right=width-30,bottom=height-50;double maxTime=Math.max(1,report.duration());
        int peak=report.analysis().samples().stream().mapToInt(s->Math.max(s.blueArea(),s.orangeArea())).max().orElse(0);
        double yMax=Math.max(10,Math.min(100,10*Math.ceil(peak*100.0/report.analysis().playable()/10)));
        g.setColor(Color.DARK_GRAY);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,19));g.drawString("领地占比趋势",left,28);g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));
        for(int i=0;i<=4;i++){double percent=yMax*i/4;int y=bottom-(bottom-top)*i/4;g.setColor(new Color(227,232,238));g.drawLine(left,y,right,y);g.setColor(Color.GRAY);g.drawString(String.format("%.1f%%",percent),10,y+5);}
        for(int i=0;i<=6;i++){int x=left+(right-left)*i/6;g.setColor(Color.GRAY);g.drawString(String.format(maxTime<10?"%.1fs":"%.0fs",maxTime*i/6),x-10,bottom+25);}
        for(int player=0;player<2;player++){
            g.setColor(player==0?BLUE:ORANGE);g.setStroke(new BasicStroke(2.5f));Path2D path=new Path2D.Double();boolean first=true;
            for(var s:report.analysis().samples()){
                double x=left+(right-left)*s.time()/maxTime,y=bottom-(bottom-top)*(player==0?s.blueArea():s.orangeArea())*100.0/report.analysis().playable()/yMax;
                if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);
            }g.draw(path);g.fillRect(right-240+player*125,15,16,4);g.drawString(player==0?report.blueName():report.orangeName(),right-218+player*125,23);
        }
        if(report.analysis().samples().isEmpty()){g.setColor(Color.GRAY);g.drawString("此对局没有采样数据",left+20,top+35);}
        g.dispose();return image;
    }
    public static BufferedImage heat(MatchReport report,boolean blue,int width,int height){
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=graphics(image);BattleAnalysis a=report.analysis();
        List<Integer> heat=blue?a.blueHeat():a.orangeHeat();int max=Math.max(a.blueHeat().stream().mapToInt(Integer::intValue).max().orElse(0),a.orangeHeat().stream().mapToInt(Integer::intValue).max().orElse(0));
        Color color=blue?BLUE:ORANGE;g.setColor(Color.DARK_GRAY);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));g.drawString((blue?"蓝方 ":"橙方 ")+(blue?report.blueName():report.orangeName())+" 移动热力图",20,28);
        double cell=Math.min((width-40.0)/a.width(),(height-85.0)/a.height()),left=(width-cell*a.width())/2,top=42;
        for(int y=0;y<a.height();y++)for(int x=0;x<a.width();x++){
            int count=heat.get(y*a.width()+x);double intensity=max==0?0:Math.log1p(count)/Math.log1p(max);
            g.setColor(new Color((int)(255+(color.getRed()-255)*intensity),(int)(255+(color.getGreen()-255)*intensity),(int)(255+(color.getBlue()-255)*intensity)));
            g.fill(new java.awt.geom.Rectangle2D.Double(left+x*cell,top+y*cell,cell+.1,cell+.1));
        }
        g.setColor(new Color(180,190,201));g.setStroke(new BasicStroke(1));g.draw(new java.awt.geom.Rectangle2D.Double(left,top,cell*a.width(),cell*a.height()));
        g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));g.setColor(Color.DARK_GRAY);g.drawString("颜色越深，到访越多；双方共用对数色阶，最大 "+max+" 次",20,height-16);g.dispose();return image;
    }
    public static BufferedImage heats(MatchReport report,int width,int height){
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=graphics(image);
        g.drawImage(heat(report,true,width/2,height),0,0,null);g.drawImage(heat(report,false,width-width/2,height),width/2,0,null);g.dispose();return image;
    }
}
