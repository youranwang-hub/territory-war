package territory.client;

import territory.analysis.*;
import territory.account.AccountData.History;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

final class AnalysisPanel extends JPanel {
    private MatchReport report;
    private final MapPanel mapPanel=new MapPanel(null);
    private final BattleScoreboard scoreboard=new BattleScoreboard();
    private final GameChartPanel trend=new GameChartPanel(false),heats=new GameChartPanel(true);
    private final DefaultListModel<BattleAnalysis.Event> events=new DefaultListModel<>();
    private final JButton word=new JButton("Word 战报"),pdf=new JButton("PDF 战报");
    private final JComboBox<Choice> matches=new JComboBox<>();
    private Consumer<String> load=id->{};
    private Runnable start=()->{};
    private boolean updating;
    private record Choice(String id,String label){public String toString(){return label;}}
    final JTabbedPane details=new JTabbedPane();
    private final JPanel body=new JPanel(new CardLayout());
    AnalysisPanel(Consumer<String> export){
        super(new BorderLayout());JPanel page=ProfilePanel.page("BATTLE REVIEW / 对局复盘","");add(page);JPanel toolbar=new JPanel(new BorderLayout(16,0));toolbar.setOpaque(false);matches.setPreferredSize(new Dimension(360,44));matches.addActionListener(e->{if(!updating&&matches.getSelectedItem() instanceof Choice choice&&(report==null||!report.id().equals(choice.id())))load.accept(choice.id());});toolbar.add(matches,BorderLayout.WEST);JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);actions.add(word);actions.add(pdf);toolbar.add(actions,BorderLayout.EAST);
        JPanel content=new JPanel(new BorderLayout(0,16));content.setOpaque(false);content.add(toolbar,BorderLayout.NORTH);JPanel data=new JPanel(new BorderLayout(0,16));data.setOpaque(false);data.add(scoreboard,BorderLayout.NORTH);details.addTab("领地趋势",trend);details.addTab("移动热力图",heats);
        JList<BattleAnalysis.Event> timeline=new JList<>(events);timeline.setBackground(UiTheme.BG);timeline.setFixedCellHeight(80);timeline.setCellRenderer(new TimelineRenderer());details.addTab("关键事件",ProfilePanel.scroll(timeline));details.addTab("初始地图",mapPanel);data.add(details,BorderLayout.CENTER);JPanel empty=new JPanel(new java.awt.GridBagLayout());empty.setOpaque(false);JPanel emptyGroup=new JPanel(new BorderLayout(0,24));emptyGroup.setOpaque(false);emptyGroup.add(ProfilePanel.empty("每一场对局，都值得复盘","完成对战后，在上方选择一场有效对局。"),BorderLayout.CENTER);JButton go=new JButton("开始一场对战");go.addActionListener(e->start.run());emptyGroup.add(go,BorderLayout.SOUTH);empty.add(emptyGroup);body.add(empty,"EMPTY");body.add(data,"DATA");content.add(body,BorderLayout.CENTER);page.add(content,BorderLayout.CENTER);matches.setEnabled(false);word.setEnabled(false);pdf.setEnabled(false);word.addActionListener(e->export.accept("docx"));pdf.addActionListener(e->export.accept("pdf"));
    }
    void onLoad(Consumer<String> callback){load=callback;}
    void onStart(Runnable callback){start=callback;}
    void restoreSelection(){if(report==null)return;updating=true;for(int i=0;i<matches.getItemCount();i++)if(matches.getItemAt(i).id().equals(report.id()))matches.setSelectedIndex(i);updating=false;}
    String setMatches(List<History> history){String selected=matches.getSelectedItem() instanceof Choice choice?choice.id():null;updating=true;matches.removeAllItems();for(History h:history)if(!h.result().equals("VOID"))matches.addItem(new Choice(h.id(),ProfilePanel.time(h.endedAt())+" · "+h.opponent()+" · "+ProfilePanel.result(h.result())));if(selected!=null)for(int i=0;i<matches.getItemCount();i++)if(matches.getItemAt(i).id().equals(selected))matches.setSelectedIndex(i);updating=false;matches.setEnabled(matches.getItemCount()>0);return report==null&&matches.getSelectedItem() instanceof Choice c?c.id():null;}
    MatchReport report(){return report;}
    void clear(){report=null;updating=true;matches.removeAllItems();updating=false;matches.setEnabled(false);events.clear();word.setEnabled(false);pdf.setEnabled(false);((CardLayout)body.getLayout()).show(body,"EMPTY");repaint();}
    void showReport(MatchReport r){report=r;mapPanel.showMap(r.map(),false);updating=true;for(int i=0;i<matches.getItemCount();i++)if(matches.getItemAt(i).id().equals(r.id()))matches.setSelectedIndex(i);updating=false;scoreboard.showReport(r);trend.showReport(r);heats.showReport(r);events.clear();r.analysis().events().forEach(events::addElement);word.setEnabled(true);pdf.setEnabled(true);((CardLayout)body.getLayout()).show(body,"DATA");revalidate();repaint();}
    private static final class TimelineRenderer extends JPanel implements ListCellRenderer<BattleAnalysis.Event>{private BattleAnalysis.Event event;public Component getListCellRendererComponent(JList<? extends BattleAnalysis.Event> list,BattleAnalysis.Event value,int i,boolean selected,boolean focus){event=value;return this;}protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();GameArt.quality(g);g.setColor(Color.WHITE);g.fillRoundRect(0,4,getWidth(),72,8,8);Color color=event.actor()==1?UiTheme.BLUE:event.actor()==2?UiTheme.ORANGE:UiTheme.MUTED;g.setColor(color);g.fillOval(22,30,12,12);g.setFont(UiTheme.font(Font.BOLD,16));g.drawString(String.format("%.1fs",event.time()),52,42);String type=switch(event.type()){case "CAPTURE"->"圈地成功";case "DEATH"->"阵亡 / 重生";case "SKILL"->"技能释放";case "SUPPLY"->"能源拾取";case "NODE"->"节点变化";case "START"->"对局开始";default->event.type();};g.drawString((event.actor()==1?"蓝方":event.actor()==2?"橙方":"对局")+" · "+type,156,30);g.setColor(UiTheme.MUTED);g.setFont(UiTheme.font(Font.PLAIN,14));g.drawString(ProfilePanel.fit(g,event.detail(),Math.max(100,getWidth()-188)),156,56);g.dispose();}}
}
