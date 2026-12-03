package territory.client;

import territory.core.SkillType;
import javax.swing.*;
import java.awt.*;

/** Two explicit slots and a common skill deck, with costs visible before selection. */
final class LoadoutPanel extends JPanel {
    private SkillType first=SkillType.SHIELD,second=SkillType.FROST;
    private int slot;
    private boolean locked;
    private final JButton[] slots={new JButton(),new JButton()};
    private final JButton[] choices=new JButton[SkillType.values().length];
    private final JLabel summary=new JLabel();
    private long changedAt;
    private final Timer transition=new Timer(16,e->{float t=Math.min(1,(System.nanoTime()-changedAt)/180_000_000f);summary.setForeground(DesignTokens.blend(UiTheme.BLUE,validChoice()?UiTheme.MUTED:DesignTokens.DANGER,t));if(t>=1)((Timer)e.getSource()).stop();});
    private void selectionFeedback(){changedAt=System.nanoTime();if(isShowing())transition.restart();}

    LoadoutPanel(String label){
        super(new BorderLayout(0,12));setOpaque(false);setBorder(BorderFactory.createEmptyBorder(0,0,0,0));
        JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);
        JLabel title=new JLabel(label);title.setFont(UiTheme.font(Font.BOLD,17));heading.add(title,BorderLayout.WEST);
        JPanel selected=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));selected.setOpaque(false);
        for(int i=0;i<2;i++){final int index=i;slots[i].addActionListener(e->{slot=index;describe();selectionFeedback();});selected.add(slots[i]);}JPanel upper=new JPanel(new BorderLayout(0,12));upper.setOpaque(false);upper.add(heading,BorderLayout.NORTH);selected.setLayout(new GridLayout(1,2,8,0));upper.add(selected,BorderLayout.SOUTH);add(upper,BorderLayout.NORTH);
        JPanel deck=new JPanel(new GridLayout(2,2,10,10));deck.setOpaque(false);
        for(SkillType type:SkillType.values()){if(type==SkillType.HASTE)continue;
            JButton choice=new JButton(cardText(type),GameArt.skill(type,30,UiTheme.INK));
            choice.setVerticalTextPosition(SwingConstants.CENTER);choice.setHorizontalTextPosition(SwingConstants.RIGHT);choice.setHorizontalAlignment(SwingConstants.LEFT);choice.setIconTextGap(10);choice.setPreferredSize(new Dimension(180,104));
            choice.putClientProperty("deck",true);
            choice.setToolTipText(description(type)+" 冷却 "+(int)type.cooldown()+" 秒。");choice.addActionListener(e->{if(locked)return;if(slot==0)first=type;else second=type;slot=1-slot;describe();selectionFeedback();});
            choices[type.ordinal()]=choice;UiTheme.button(choice,false);deck.add(choice);
        }add(deck,BorderLayout.CENTER);summary.setFont(UiTheme.font(Font.BOLD,14));summary.setForeground(UiTheme.MUTED);add(summary,BorderLayout.SOUTH);describe();addHierarchyListener(e->{if(!isShowing())transition.stop();});
    }
    SkillType first(){return first;}
    SkillType second(){return second;}
    boolean validChoice(){return first!=second;}
    void locked(boolean value){locked=value;for(JButton b:slots)b.setEnabled(!value);for(JButton b:choices)if(b!=null)b.setEnabled(!value);describe();}
    private String cardText(SkillType type){String selected=type==first?" · Q":type==second?" · E":"";return "<html><b>"+type+selected+"</b><br>"+(int)type.cost()+" 能源 · "+(int)type.cooldown()+"秒冷却<br><span style='font-size:11px'>"+shortDescription(type)+"</span></html>";}
    private static String shortDescription(SkillType skill){return switch(skill){case SHIELD->"抵挡一次轨迹切断";case FROST->"范围内减缓对手";case RETREAT->"撤回己方出生点";case OVERLOAD->"暂时提高能源恢复";default->"短时提高移动速度";};}
    static String description(SkillType skill){return switch(skill){
        case HASTE->"疾行：短时间提高移动速度，抢先完成扩张。";
        case SHIELD->"轨迹护盾：临时保护暴露的轨迹，安全返回领地。";
        case FROST->"寒霜干扰：减缓对手移动，争取拦截机会。";
        case RETREAT->"紧急撤离：立即撤回安全领地，放弃当前轨迹。";
        case OVERLOAD->"能源超载：暂时提高能源恢复，衔接后续技能。";
    };}
    private void describe(){
        slots[0].setText("Q  / "+first);slots[1].setText("E  / "+second);
        for(int i=0;i<2;i++){slots[i].putClientProperty("selected",i==slot);slots[i].repaint();}
        for(SkillType type:SkillType.values()){if(type==SkillType.HASTE)continue;JButton b=choices[type.ordinal()];b.setText(cardText(type));b.putClientProperty("selected",type==first||type==second);b.repaint();}
        summary.setForeground(validChoice()?UiTheme.MUTED:new Color(180,81,47));
        summary.setText(!validChoice()?"两个槽位不能装备同一种技能":locked?"已锁定 · 等待双方就绪":"已装配 Q："+first+" / E："+second);summary.setVisible(true);
    }
}
