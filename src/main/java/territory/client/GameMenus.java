package territory.client;

import javax.swing.*;
import java.awt.*;
import territory.core.SkillType;

/** Secondary information lives behind explicit player-controlled menus. */
final class GameMenus extends JPanel {
    final JTabbedPane settings=new JTabbedPane(),help=new JTabbedPane();
    GameMenus(AudioController audio,JLabel notice,JComponent connection,Runnable beforeOpen){
        super(new FlowLayout(FlowLayout.RIGHT,8,0));setOpaque(false);
        JPanel sound=new JPanel(new BorderLayout(0,20));sound.setBorder(BorderFactory.createEmptyBorder(24,24,24,24));
        sound.add(new JLabel("音频设置"),BorderLayout.NORTH);sound.add(new AudioControls(audio,notice),BorderLayout.CENTER);settings.addTab("声音",sound);
        if(connection!=null){connection.setBorder(BorderFactory.createEmptyBorder(24,24,24,24));settings.addTab("服务器",connection);}
        help.addTab("基本规则",text("圈地与胜负","离开己方领地会留下轨迹。安全返回己方领地，即可圈下封闭区域。<br><br>切断对手暴露的轨迹可使对手阵亡；自己的轨迹也需要保护。<br><br>单局 3 分钟，结束时领地更多的一方获胜。地图拾取物提供能源，拾取后消失。"));
        help.addTab("操作",text("移动与技能","长按空格 0.25 秒触发默认加速，持续 3 秒，冷却 8 秒，无能源消耗；持续按住会在冷却结束后再次触发。本地橙方使用 Shift 加速。<br><br>在线：WASD 或方向键移动，Q / E 施放技能，也可点击己方技能卡。<br><br>本地双人：蓝方 WASD、Q / E；橙方方向键、U / O。<br><br>Enter 开始或暂停，Esc 打开菜单，R 重新备战（仅本地模式）。<br><br>备战时先点击技能槽，再选择技能卡；两个槽位需选择不同技能。"));
        help.addTab("对战模式",text("竞技与好友","竞技匹配：匹配其他玩家，对局胜负计入 Elo 积分。<br><br>好友房间：创建房间后将六位房间号分享给好友，或输入房间号加入。记录战绩，不计竞技积分。"));
        JPanel skills=new JPanel(new GridLayout(0,1,0,12));skills.setBorder(BorderFactory.createEmptyBorder(20,20,20,20));
        for(SkillType type:SkillType.values())if(type!=SkillType.HASTE)skills.add(new JLabel("<html><b>"+type+"</b>　"+(int)type.cost()+" 能源 / "+(int)type.cooldown()+" 秒冷却<br>"+LoadoutPanel.description(type)+"</html>"));help.addTab("技能",skills);
        JButton instructions=new JButton("游戏说明"),options=new JButton("设置");instructions.setIcon(new MenuIcon(false));options.setIcon(new MenuIcon(true));instructions.setToolTipText("游戏说明");options.setToolTipText("设置");instructions.getAccessibleContext().setAccessibleName("游戏说明");options.getAccessibleContext().setAccessibleName("设置");instructions.setText("");options.setText("");instructions.putClientProperty("compact",true);options.putClientProperty("compact",true);add(instructions);add(options);
        instructions.addActionListener(e->{beforeOpen.run();show("游戏说明",help);});options.addActionListener(e->{beforeOpen.run();show("设置",settings);});UiTheme.polish(this);UiTheme.polish(help);UiTheme.polish(settings);UiTheme.tabs(help);UiTheme.tabs(settings);
        settings.setPreferredSize(new Dimension(600,360));help.setPreferredSize(new Dimension(640,460));
    }
    private JPanel text(String title,String body){
        JPanel panel=new JPanel(new BorderLayout(0,20));panel.setBorder(BorderFactory.createEmptyBorder(24,24,24,24));JLabel heading=new JLabel(title);heading.setFont(UiTheme.font(Font.BOLD,26));panel.add(heading,BorderLayout.NORTH);
        JLabel label=new JLabel("<html><div style='width:400px'>"+body+"</div></html>");label.setFont(UiTheme.font(Font.PLAIN,16));panel.add(label,BorderLayout.CENTER);return panel;
    }
    void showGuide(){show("游戏说明",help);}
    private void show(String title,JComponent content){JOptionPane.showMessageDialog(this,content,title,JOptionPane.PLAIN_MESSAGE);}
    static void notifications(JLabel label){
        label.setFont(UiTheme.font(Font.BOLD,14));label.setForeground(new Color(170,50,30));label.setVisible(false);
        label.addPropertyChangeListener("text",e->{String text=String.valueOf(e.getNewValue());label.setVisible(text.matches(".*(失败|无法|无效|请输入|请选择|中断|超时|不可用|不同的技能|重连).*"));});
    }
}
