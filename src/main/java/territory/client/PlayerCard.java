package territory.client;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import territory.account.AccountData.Profile;
final class PlayerCard extends JPanel {
    private Profile profile;
    PlayerCard(){setPreferredSize(new Dimension(0,224));setOpaque(false);}
    void showProfile(Profile p){profile=p;repaint();}
    @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);int w=getWidth(),h=getHeight();g.setColor(UiTheme.INK);g.fillRoundRect(0,0,w,h,12,12);g.clip(new RoundRectangle2D.Double(0,0,w,h,12,12));g.setColor(new Color(36,87,245,34));Polygon slash=new Polygon(new int[]{w-220,w,w,w-360},new int[]{0,0,h,h},4);g.fill(slash);
        g.setColor(UiTheme.BLUE);g.fillRoundRect(24,48,104,104,12,12);GameArt.arrow(g,76,100,64,Color.WHITE,0);
        g.setColor(new Color(165,182,211));g.setFont(UiTheme.font(Font.BOLD,12));g.drawString(profile==null?"PIONEER / 开拓者":"LV."+profile.level()+"   ·   "+profile.coins()+" 疆域币",152,52);g.setColor(Color.WHITE);g.setFont(UiTheme.font(Font.BOLD,30));g.drawString(profile==null?"新的旅程":ProfilePanel.fit(g,profile.username(),Math.max(180,w-520)),152,96);
        g.setFont(UiTheme.font(Font.PLAIN,14));g.setColor(new Color(205,214,229));g.drawString(profile==null?"登录后开启竞技旅程":ProfilePanel.title(profile.title()),152,128);
        if(profile!=null){int right=w-228;GameBadges.rank(profile.rank(),80).paintIcon(this,g,right-92,52);g.setColor(Color.WHITE);g.setFont(UiTheme.font(Font.BOLD,16));g.drawString(profile.rank(),right,62);g.setFont(UiTheme.font(Font.BOLD,44));g.drawString(Integer.toString(profile.rating()),right,110);g.setFont(UiTheme.font(Font.PLAIN,12));g.setColor(new Color(172,190,217));g.drawString("ELO RATING",right,135);
            g.setFont(UiTheme.font(Font.PLAIN,13));g.setColor(new Color(205,214,229));g.drawString("EXP "+profile.levelExp()+" / "+profile.nextExp(),152,151);UiTheme.progress(g,152,157,Math.max(100,w-440),4,profile.levelExp()/(double)profile.nextExp(),DesignTokens.ENERGY);
            int next=GameBadges.nextThreshold(profile.rating());int lower=GameBadges.lowerThreshold(profile.rating());String label=next<0?"已达最高段位":("距 "+territory.account.Rating.rank(next)+" 还差 "+(next-profile.rating())+" 分");g.drawString(label,152,178);UiTheme.progress(g,152,192,Math.max(100,w-200),4,next<0?1:(profile.rating()-lower)/(double)Math.max(1,next-lower),UiTheme.BLUE);
        }g.dispose();}
}