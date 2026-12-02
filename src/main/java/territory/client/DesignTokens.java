package territory.client;

import java.awt.*;

/** Central visual contract. All dimensions use a four-pixel spacing scale. */
final class DesignTokens {
    static final Color BACKGROUND=Color.decode("#F7F6F2"),SURFACE=Color.WHITE,TEXT=Color.decode("#131C2E"),SECONDARY=Color.decode("#64748B"),BORDER=Color.decode("#E2E8F0");
    static final Color BLUE=Color.decode("#2457F5"),ORANGE=Color.decode("#FF641F"),ENERGY=Color.decode("#F5C542"),SUCCESS=Color.decode("#16A34A"),DANGER=Color.decode("#DC2626");
    static final int UNIT=8,SMALL=8,GAP=16,PADDING=24,RADIUS=16,CONTROL_RADIUS=10,HOVER_MS=120;
    static final int TITLE=32,PAGE_TITLE=24,BODY=14,CAPTION=12,METRIC=44;
    private static final String FAMILY=chooseFont();
    private static String chooseFont(){var available=java.util.Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());for(String family:new String[]{"Microsoft YaHei UI","Microsoft YaHei","Noto Sans CJK SC","PingFang SC"})if(available.contains(family))return family;return Font.DIALOG;}
    static Font font(int style,int size){return new Font(FAMILY,style,size);}
    static Color blend(Color a,Color b,float t){return new Color((int)(a.getRed()+(b.getRed()-a.getRed())*t),(int)(a.getGreen()+(b.getGreen()-a.getGreen())*t),(int)(a.getBlue()+(b.getBlue()-a.getBlue())*t));}
}