package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.sql.*;
import javax.imageio.ImageIO;
import territory.account.*;
import territory.account.AccountData.*;
import territory.analysis.MatchReport;

/** Optional visual audit against a consistent, read-only snapshot of existing project data. */
public final class V3VisualTest {
    private static void layout(Container c){c.invalidate();c.doLayout();for(Component child:c.getComponents())if(child instanceof Container nested)layout(nested);}
    private static void playerPreview(NetworkApp app,Profile p)throws Exception{
        // Rendering-only fixture: no session is forged and no server action is performed.
        var field=NetworkApp.class.getDeclaredField("playerEntry");field.setAccessible(true);JButton player=(JButton)field.get(app);player.setVisible(true);player.setText(p.username()+" · "+p.rating()+" ELO");
        field=NetworkApp.class.getDeclaredField("accountEntry");field.setAccessible(true);((JButton)field.get(app)).setVisible(false);field=NetworkApp.class.getDeclaredField("match");field.setAccessible(true);((JButton)field.get(app)).setText("开始竞技匹配");
    }
    private static void save(JComponent panel,Path path)throws Exception{
        double scale=panel.getGraphicsConfiguration()==null?1:panel.getGraphicsConfiguration().getDefaultTransform().getScaleX();BufferedImage image=new BufferedImage((int)Math.ceil(panel.getWidth()*scale),(int)Math.ceil(panel.getHeight()*scale),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.scale(scale,scale);panel.printAll(g);g.dispose();ImageIO.write(image,"png",path.toFile());
    }
    public static void main(String[] args)throws Exception{
        boolean desktop=args.length>0&&args[0].equals("--desktop");Path root=Path.of("build/ui-v3");Files.createDirectories(root);Path output=root.resolve(desktop?"desktop":"after");Files.createDirectories(output);
        Path source=Path.of("data/territory-war.db").toAbsolutePath();if(!Files.exists(source))throw new IllegalStateException("Visual audit requires an existing project database; no player data will be invented");
        Path copy=Files.createTempDirectory(root,"readonly-snapshot-").resolve("snapshot.db");long id;
        Class.forName("org.sqlite.JDBC");try(Connection c=DriverManager.getConnection("jdbc:sqlite:file:"+source.toString().replace('\\','/')+"?mode=ro")){
            try(Statement q=c.createStatement();ResultSet r=q.executeQuery("SELECT id FROM users ORDER BY matches DESC,id LIMIT 1")){if(!r.next())throw new IllegalStateException("No existing player data");id=r.getLong(1);}
            try(PreparedStatement backup=c.prepareStatement("VACUUM INTO ?")){backup.setString(1,copy.toAbsolutePath().toString());backup.execute();}
        }
        SqliteAccountRepository repo=new SqliteAccountRepository(copy);Dashboard data=new Dashboard(repo.profile(id),repo.history(id),repo.leaderboard());MatchReport selected=null;for(History h:data.history())try{selected=repo.report(id,h.id());break;}catch(IllegalArgumentException ignored){}
        final MatchReport report=selected;NetworkApp[] app={null};JFrame[] frame={null};
        SwingUtilities.invokeAndWait(()->{try{app[0]=new NetworkApp();app[0].previewScreen();app[0].profiles.show(data);app[0].analysis.setMatches(data.history());if(report!=null)app[0].analysis.showReport(report);playerPreview(app[0],data.profile());if(desktop){frame[0]=new JFrame("Territory War V3 · read-only visual audit");frame[0].setIconImages(BrandIcon.windowIcons());}}catch(Exception e){throw new RuntimeException(e);}});
        try{
            for(int[] size:new int[][]{{1100,800},{1280,900},{1600,900}})for(int page=0;page<8;page++){
                final int selectedPage=page;SwingUtilities.invokeAndWait(()->{app[0].tabs.setSelectedIndex(Math.min(selectedPage,5));if(selectedPage>=5)app[0].analysis.details.setSelectedIndex(selectedPage-5);if(desktop){frame[0].setContentPane(app[0]);frame[0].setSize(size[0],size[1]);frame[0].setLocationRelativeTo(null);frame[0].setVisible(true);frame[0].validate();}else app[0].setSize(size[0],size[1]);layout(app[0]);});
                if(desktop)Thread.sleep(120);Throwable[] error={null};SwingUtilities.invokeAndWait(()->{try{if(desktop&&!frame[0].isShowing())throw new AssertionError("Window is not showing");save(app[0],output.resolve("page-"+selectedPage+"-"+size[0]+"x"+size[1]+".png"));}catch(Throwable e){error[0]=e;}});if(error[0]!=null)throw new AssertionError(error[0]);
            }
        }finally{SwingUtilities.invokeAndWait(()->{if(frame[0]!=null)frame[0].dispose();app[0].close();});}
        System.out.println("PASS: V3 all pages at 1100x800 / 1280x900 / 1600x900; existing data snapshot, "+(desktop?"native window":"offscreen")+"; original database opened read-only");
    }
}
