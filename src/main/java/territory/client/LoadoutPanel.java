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
    LoadoutPanel(String label){
        super(new BorderLayout(0,12));setOpaque(false);setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);
        JLabel title=new JLabel(label);title.setFont(UiTheme.font(Font.BOLD,17));heading.add(title,BorderLayout.WEST);
        JPanel selected=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));selected.setOpaque(false);
        for(int i=0;i<2;i++){final int index=i;slots[i].addActionListener(e->{slot=index;describe();});selected.add(slots[i]);}heading.add(selected,BorderLayout.EAST);add(heading,BorderLayout.NORTH);
        JPanel deck=new JPanel(new GridLayout(1,4,10,0));deck.setOpaque(false);
        for(SkillType type:SkillType.values()){if(type==SkillType.HASTE)continue;
            JButton choice=new JButton("<html><b>"+type+"</b><br><span style='font-size:22px'>"+(int)type.cost()+"</span> 能源</html>",GameArt.skill(type,32,UiTheme.INK));
            choice.setVerticalTextPosition(SwingConstants.BOTTOM);choice.setHorizontalTextPosition(SwingConstants.CENTER);choice.setIconTextGap(10);choice.setPreferredSize(new Dimension(130,132));
            choice.putClientProperty("deck",true);
            choice.setToolTipText(description(type)+" 冷却 "+(int)type.cooldown()+" 秒。");choice.addActionListener(e->{if(locked)return;if(slot==0)first=type;else second=type;slot=1-slot;describe();});
            choices[type.ordinal()]=choice;UiTheme.button(choice,false);deck.add(choice);
        }add(deck,BorderLayout.CENTER);summary.setFont(UiTheme.font(Font.BOLD,14));summary.setForeground(UiTheme.MUTED);add(summary,BorderLayout.SOUTH);describe();
    }
    SkillType first(){return first;}
    SkillType second(){return second;}
    boolean validChoice(){return first!=second;}
    void locked(boolean value){locked=value;for(JButton b:slots)b.setEnabled(!value);for(JButton b:choices)if(b!=null)b.setEnabled(!value);describe();}
    static String description(SkillType skill){return switch(skill){
        case HASTE->"疾行：短时间提高移动速度，抢先完成扩张。";
        case SHIELD->"轨迹护盾：临时保护暴露的轨迹，安全返回领地。";
        case FROST->"寒霜干扰：减缓对手移动，争取拦截机会。";
        case RETREAT->"紧急撤离：立即撤回安全领地，放弃当前轨迹。";
        case OVERLOAD->"能源超载：暂时提高能源恢复，衔接后续技能。";
    };}
    private void describe(){
        slots[0].setText("01 / "+first);slots[1].setText("02 / "+second);
        for(int i=0;i<2;i++){slots[i].putClientProperty("selected",i==slot);slots[i].repaint();}
        for(SkillType type:SkillType.values()){if(type==SkillType.HASTE)continue;JButton b=choices[type.ordinal()];b.putClientProperty("selected",type==(slot==0?first:second));b.repaint();}
        summary.setForeground(validChoice()?UiTheme.MUTED:new Color(180,81,47));
        summary.setText("两个槽位不能装备同一种技能");summary.setVisible(!validChoice());
    }
}
