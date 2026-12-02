package territory.client;

import javax.swing.*;
import java.awt.*;

final class AudioControls extends JPanel {
    AudioControls(AudioController audio,JLabel status){
        setLayout(new FlowLayout(FlowLayout.LEFT,12,12));JCheckBox music=new JCheckBox("音乐"),effects=new JCheckBox("音效",true);JSlider volume=new JSlider(0,100,30);volume.setPreferredSize(new Dimension(220,30));
        add(music);add(effects);add(new JLabel("音乐音量"));add(volume);
        JSlider effectVolume=new JSlider(0,100,30);effectVolume.setPreferredSize(new Dimension(140,30));add(new JLabel("音效音量"));add(effectVolume);effectVolume.addChangeListener(e->audio.effectsVolume(effectVolume.getValue()/100.0));
        music.addActionListener(e->audio.music(music.isSelected()));effects.addActionListener(e->audio.effects(effects.isSelected()));volume.addChangeListener(e->audio.volume(volume.getValue()/100.0));
        music.setToolTipText("启用原创合成背景音乐；没有音频设备时仍可正常游戏");status.setToolTipText("音频状态与操作结果显示于此");
    }
}
