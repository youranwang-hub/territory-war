package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import territory.account.AccountData.*;

/** Isolated UI fixtures only; never used by the production client or screenshot data source. */
public final class V3UiTest {
    private static JButton button(Container root,String text){for(Component c:root.getComponents()){if(c instanceof JButton b&&text.equals(b.getText()))return b;if(c instanceof Container nested){JButton found=button(nested,text);if(found!=null)return found;}}return null;}
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    private static History history(String id,String result){return new History(id,"2026-12-01T00:00:00Z","Opponent","竞技匹配",result,40,25,1,0,2,16,"时间结束");}
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            check(GameBadges.nextThreshold(1185)==1200&&GameBadges.nextThreshold(1200)==1400&&GameBadges.nextThreshold(1800)==-1,"Rank progress diverges from existing rank function");
            JTabbedPane tabs=new JTabbedPane();tabs.addTab("对战",new JPanel());AtomicReference<String> report=new AtomicReference<>(),title=new AtomicReference<>();int[] actions={0};ProfilePanel profile=new ProfilePanel(tabs,title::set,report::set,()->actions[0]++,()->actions[0]++);
            Profile p=new Profile("UiFixture",1185,"白银",4,1,0,1,1,"FIRST_MATCH",List.of("FIRST_MATCH"));profile.show(new Dashboard(p,List.of(history("match-one","WIN")),List.of(new Leader(1,"UiFixture",1185,"白银",4,1,"FIRST_MATCH"))));
            profile.historyList.setSelectedIndex(0);profile.historyList.getActionMap().get("report").actionPerformed(new ActionEvent(profile,0,"report"));check("match-one".equals(report.get()),"History record did not retain report ID");button((Container)tabs.getComponentAt(2),"导出战绩").doClick(0);button((Container)tabs.getComponentAt(2),"打开本地战报").doClick(0);check(actions[0]==2,"History toolbar lost export/read actions");
            AnalysisPanel analysis=new AnalysisPanel(ext->{});AtomicReference<String> load=new AtomicReference<>();analysis.onLoad(load::set);String first=analysis.setMatches(List.of(history("void","VOID"),history("newest","WIN"),history("older","LOSS")));check("newest".equals(first),"Default report includes void match");
            JComboBox<?> chooser=findCombo(analysis);chooser.setSelectedIndex(1);check("older".equals(load.get()),"Analysis chooser did not load selected match");int[] start={0};analysis.onStart(()->start[0]++);analysis.clear();button(analysis,"开始一场对战").doClick(0);check(start[0]==1&&!chooser.isEnabled(),"Empty analysis has no actionable guide");
            profile.clear();check(profile.historyList.getModel().getSize()==0,"Logout retained history");
            check(BrandIcon.windowIcons().size()==3,"Missing branded window icons");
        });System.out.println("PASS: V3 rank thresholds, record IDs, export/read actions, void filtering, report choice, empty guidance, clearing and window icons");
    }
    private static JComboBox<?> findCombo(Container c){for(Component child:c.getComponents()){if(child instanceof JComboBox<?> combo)return combo;if(child instanceof Container nested){JComboBox<?> found=findCombo(nested);if(found!=null)return found;}}return null;}
}
