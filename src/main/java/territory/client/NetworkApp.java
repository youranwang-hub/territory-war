package territory.client;

import territory.net.*;
import territory.account.AccountData.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import static java.util.Map.entry;
import territory.analysis.*;
import java.nio.file.Path;

/** Account/lobby requests and all socket traffic run outside the Swing event thread. */
public final class NetworkApp extends JPanel implements AutoCloseable {
    static {UiTheme.install();}
    private final JTextField host=new JTextField("127.0.0.1",10),port=new JTextField("5050",4),room=new JTextField(6),username=new JTextField(9);
    private final JPasswordField password=new JPasswordField(9);
    private final JButton login=new JButton("登录"),register=new JButton("注册并登录"),logout=new JButton("退出账号"),refresh=new JButton("刷新资料");
    private final JButton create=new JButton("创建好友房间"),join=new JButton("加入房间"),match=new JButton("开始竞技匹配"),ready=new JButton("准备"),leave=new JButton("离开房间");
    private final JButton playerEntry=new JButton();
    private final JButton accountEntry=new JButton("登录 / 注册");
    private final JLabel status=new JLabel("登录账号，开始你的下一场领地争夺。"),identity=new JLabel("未登录");
    final BattleView view=new BattleView();
    final ResultPanel result=new ResultPanel();
    private boolean reviewRequested;
    private String currentMatch="";private Snapshot finalSnapshot;
    final JTabbedPane tabs=new JTabbedPane();
    final ProfilePanel profiles;
    private final MapPanel mapPanel=new MapPanel(command->{if(this.connection!=null)this.connection.send(command);});
    private final LoadoutPanel loadout=new LoadoutPanel("战术装配");
    private GameConnection connection;
    private AccountClient accountClient;
    private AccountClient.Login session;
    private boolean busy,disposed,resultRefreshed;
    private boolean reconnecting,resumeAttempt;
    private long reconnectUntil;
    private javax.swing.Timer reconnectTimer;
    private String lastStatus="WAITING",resumeCode;
    private Dashboard dashboard;
    private final GrowthFeedback growth=new GrowthFeedback(this::repaint);
    @Override protected void paintChildren(Graphics graphics){super.paintChildren(graphics);if(!shownPlay.equals("RESULT"))growth.paint((Graphics2D)graphics,getWidth(),getHeight());}
    final ShopPanel shop=new ShopPanel(this::shopAction);
    final AnalysisPanel analysis=new AnalysisPanel(this::exportReport);
    private final AudioController audio=new AudioController(text->SwingUtilities.invokeLater(()->status.setText(text)));
    private final JPanel authCard=UiTheme.card("欢迎，开拓者"),shell=new JPanel(new CardLayout()),play=new JPanel(new CardLayout()),navigation=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));

    private final java.util.List<JButton> navigationButtons=new ArrayList<>();
    final PreparationPanel preparation=new PreparationPanel(loadout,mapPanel,ready);
    private final LobbyPanel lobby;
    private String shownRoot="ENTRY",shownPlay="HOME";
    public NetworkApp(){
        host.setName("serverHost");port.setName("serverPort");username.setName("username");password.setName("password");room.setName("roomCode");
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);setBorder(BorderFactory.createEmptyBorder(18,24,12,24));setPreferredSize(new Dimension(1280,900));
        GameNavigationBar header=new GameNavigationBar(navigation);header.setName("appHeader");header.setBorder(BorderFactory.createEmptyBorder(0,0,16,0));
        JLabel brand=new JLabel("TERRITORY WAR",new BrandIcon(),SwingConstants.LEFT);brand.setFont(new Font("Segoe UI",Font.BOLD,18));brand.setForeground(UiTheme.INK);header.add(brand,BorderLayout.WEST);
        JPanel accountActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));accountActions.add(identity);accountActions.add(refresh);accountActions.add(logout);accountActions.add(leave);accountActions.add(playerEntry);playerEntry.setIcon(GameBadges.avatar(32));playerEntry.addActionListener(e->showPlayerMenu());header.add(accountActions,BorderLayout.EAST);add(header,BorderLayout.NORTH);
        authCard.setPreferredSize(new Dimension(330,560));

        UiTheme.field(authCard,"玩家账号",username);UiTheme.field(authCard,"密码",password);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));register.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));login.setAlignmentX(0);register.setAlignmentX(0);
        authCard.add(login);authCard.add(Box.createVerticalStrut(8));authCard.add(register);authCard.add(Box.createVerticalStrut(24));

        JPanel serverFields=new JPanel();serverFields.setOpaque(false);serverFields.setLayout(new BoxLayout(serverFields,BoxLayout.Y_AXIS));serverFields.setAlignmentX(0);
        UiTheme.field(serverFields,"服务器地址",host);UiTheme.field(serverFields,"端口",port);
        authCard.add(Box.createVerticalGlue());GameMenus menus=new GameMenus(audio,status,serverFields,()->{});accountActions.add(menus);accountEntry.addActionListener(e->showLogin());accountActions.add(accountEntry);identity.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));identity.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(session==null)showLogin();else tabs.setSelectedIndex(1);}});
        JPanel entry=new JPanel(new BorderLayout(24,0));entry.setBorder(BorderFactory.createEmptyBorder(36,0,36,0));entry.add(new GameArt(),BorderLayout.CENTER);entry.add(authCard,BorderLayout.EAST);shell.add(entry,"ENTRY");
        username.setToolTipText("3–20 位字母、数字或下划线，不区分大小写");password.setToolTipText("8–128 个字符，不保存明文密码");
        lobby=new LobbyPanel(match,create,join,room,this::showLogin,menus::showGuide);play.add(lobby,"HOME");
        play.add(preparation,"PREP");play.add(view,"BATTLE");play.add(result,"RESULT");result.again.addActionListener(e->{if(finalSnapshot==null||busy)return;if(finalSnapshot.ranked()){result.again.setEnabled(false);}if(finalSnapshot.ranked()){disconnect();connect("MATCH");}else if(connection!=null){connection.send((result.ownReady()?"CANCEL_REMATCH ":"REMATCH ")+currentMatch);status.setText("等待双方返回原房间");}});result.home.addActionListener(e->{disconnect();showPlay("HOME");tabs.setSelectedIndex(0);});result.review.addActionListener(e->{if(analysis.report()!=null&&analysis.report().id().equals(result.matchId()))tabs.setSelectedComponent(analysis);else{reviewRequested=true;if(!busy)loadReport(result.matchId());}});
        tabs.putClientProperty("navigation.hidden",true);tabs.addTab("开始游戏",play);profiles=new ProfilePanel(tabs,this::selectTitle,this::loadReport,this::exportHistory,this::readLocal);tabs.addTab("对局分析",analysis);tabs.addTab("商城 / 装备",shop);
        navigation.setLayout(new FlowLayout(FlowLayout.CENTER,8,0));navigation.setPreferredSize(new Dimension(0,52));
        for(int i=0;i<tabs.getTabCount();i++){final int index=i;JButton nav=new JButton(new String[]{"对战","档案","战绩","排行","收藏","复盘","商城"}[i]);nav.addActionListener(e->tabs.setSelectedIndex(index));nav.putClientProperty("navigation",true);nav.setAlignmentX(0);nav.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));navigationButtons.add(nav);navigation.add(nav);}
        header.links(navigationButtons);analysis.onLoad(id->loadReport(id));analysis.onStart(()->tabs.setSelectedIndex(0));JButton backResult=new JButton("返回本局结算");backResult.addActionListener(e->{tabs.setSelectedIndex(0);showPlay("RESULT");});analysis.add(backResult,BorderLayout.SOUTH);tabs.addChangeListener(e->updateNavigation());
        JPanel gameShell=new JPanel(new BorderLayout(24,0));gameShell.add(tabs,BorderLayout.CENTER);shell.add(gameShell,"GAME");add(shell,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout());bottom.setBorder(BorderFactory.createEmptyBorder());status.setForeground(UiTheme.MUTED);bottom.add(status,BorderLayout.CENTER);
        GameMenus.notifications(status);add(bottom,BorderLayout.SOUTH);
        login.addActionListener(e->authenticate(false));register.addActionListener(e->authenticate(true));logout.addActionListener(e->logout());refresh.addActionListener(e->refresh());
        create.addActionListener(e->{if(session==null)showLogin();else connect("CREATE");});match.addActionListener(e->{if(session==null)showLogin();else connect("MATCH");});join.addActionListener(e->{if(session==null)showLogin();else connect("JOIN "+room.getText().trim());});
        ready.addActionListener(e->{if(connection!=null){
            if(!loadout.validChoice()){status.setText("请选择两个不同技能");return;}
            connection.send("LOADOUT "+loadout.first().name()+" "+loadout.second().name());connection.send("READY");ready.setText("已准备 · 等待对手");ready.setEnabled(false);loadout.locked(true);view.requestFocusInWindow();
        }});
        leave.addActionListener(e->disconnect());
        view.onCast((owner,slot)->cast(slot));
        new KeyboardControls(view,Map.ofEntries(entry(KeyEvent.VK_W,()->move("UP")),entry(KeyEvent.VK_UP,()->move("UP")),
            entry(KeyEvent.VK_S,()->move("DOWN")),entry(KeyEvent.VK_DOWN,()->move("DOWN")),
            entry(KeyEvent.VK_A,()->move("LEFT")),entry(KeyEvent.VK_LEFT,()->move("LEFT")),
            entry(KeyEvent.VK_D,()->move("RIGHT")),entry(KeyEvent.VK_RIGHT,()->move("RIGHT")),
            entry(KeyEvent.VK_ESCAPE,()->{for(Component c:getComponents())if("appHeader".equals(c.getName()))c.setVisible(!c.isVisible());}),entry(KeyEvent.VK_SPACE,()->cast(2)),entry(KeyEvent.VK_Q,()->cast(0)),entry(KeyEvent.VK_E,()->cast(1))));
        audio.clicks(this);UiTheme.polish(this);UiTheme.button(login,true);UiTheme.button(match,true);UiTheme.button(ready,true);updateNavigation();controls();shownRoot="GAME";((CardLayout)shell.getLayout()).show(shell,"GAME");
    }
    private JPanel mode(String title,JButton action,JTextField input){
        JPanel panel=UiTheme.card(title);panel.add(Box.createVerticalGlue());
        if(input!=null){input.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));input.setAlignmentX(0);panel.add(input);panel.add(Box.createVerticalStrut(8));}
        action.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));action.setAlignmentX(0);panel.add(action);return panel;
    }
    private void updateNavigation(){for(int i=0;i<navigationButtons.size();i++){JButton b=navigationButtons.get(i);b.putClientProperty("selected",i==tabs.getSelectedIndex());b.setEnabled(tabs.isEnabledAt(i));b.repaint();}}
    void showPlay(String mode){boolean changed=!shownPlay.equals(mode);if(changed){shownPlay=mode;((CardLayout)play.getLayout()).show(play,mode);}navigation.setVisible(!mode.equals("BATTLE"));if(changed)for(Component c:getComponents())if("appHeader".equals(c.getName()))c.setVisible(!mode.equals("BATTLE"));setBorder(BorderFactory.createEmptyBorder(mode.equals("BATTLE")?0:18,mode.equals("BATTLE")?0:24,mode.equals("BATTLE")?0:24,mode.equals("BATTLE")?0:24));if(mode.equals("BATTLE"))SwingUtilities.invokeLater(()->{view.setFocusable(true);view.requestFocusInWindow();});}
    private void showLogin(){shownRoot="ENTRY";((CardLayout)shell.getLayout()).show(shell,"ENTRY");revalidate();repaint();}
    void previewScreen(){((CardLayout)shell.getLayout()).show(shell,"GAME");shell.revalidate();}
    private void controls(){
        shop.busy(busy);
        boolean logged=session!=null,connected=connection!=null||reconnecting;
        login.setEnabled(!busy&&!logged);register.setEnabled(!busy&&!logged);logout.setEnabled(!busy&&logged&&!connected);refresh.setEnabled(!busy&&logged);
        host.setEnabled(!busy&&!logged);port.setEnabled(!busy&&!logged);username.setEnabled(!busy&&!logged);password.setEnabled(!busy&&!logged);
        create.setEnabled(!busy&&!connected);join.setEnabled(!busy&&!connected);match.setEnabled(!busy&&!connected);match.setText(logged?"开始竞技匹配":"登录并开始匹配");
        room.setEnabled(!busy&&logged&&!connected);leave.setEnabled(!busy&&connected);
        if(!connected)ready.setEnabled(false);
        identity.setText(logged?session.username():"未登录");
        accountEntry.setVisible(!logged);refresh.setVisible(false);logout.setVisible(false);identity.setVisible(false);playerEntry.setVisible(logged);playerEntry.setText(logged?(session.username()+" · "+(dashboard==null?"":"Lv."+dashboard.profile().level()+" · "+dashboard.profile().rating()+" ELO")):"");leave.setVisible(connected);
        if(!connected){showPlay("HOME");for(int i=1;i<tabs.getTabCount();i++)tabs.setEnabledAt(i,true);}
        String root=logged||!shownRoot.equals("ENTRY")?"GAME":"ENTRY";if(!shownRoot.equals(root)){shownRoot=root;((CardLayout)shell.getLayout()).show(shell,root);}
        if(dashboard!=null)lobby.profile(dashboard.profile());updateNavigation();
    }
    private int targetPort(){int value=Integer.parseInt(port.getText().trim());if(value<1||value>65535)throw new IllegalArgumentException("端口需为 1–65535");return value;}
    private record Auth(AccountClient client,AccountClient.Login login,Dashboard dashboard){}
    private void authenticate(boolean registering){
        final int targetPort;try{targetPort=targetPort();}catch(IllegalArgumentException e){status.setText("请输入有效端口");return;}
        String address=host.getText().trim(),name=username.getText().trim();
        if(address.isEmpty()){status.setText("请输入服务器地址");return;}
        char[] secret=password.getPassword();
        task(()->{
            try{
                AccountClient client=new AccountClient(address,targetPort);
                if(registering)client.register(name,secret);
                AccountClient.Login signed=client.login(name,secret);return new Auth(client,signed,client.dashboard(signed.token()));
            }finally{Arrays.fill(secret,'\0');}
        },auth->{accountClient=auth.client();session=auth.login();password.setText("");dashboard=auth.dashboard();displayDashboard(dashboard);status.setText("登录成功 · 快速匹配计 Elo；好友房间只记录战绩");});
    }
    private <T>void task(Callable<T> operation,Consumer<T> success){
        if(busy||disposed)return;busy=true;controls();status.setText("正在处理……");
        new SwingWorker<T,Void>(){
            protected T doInBackground()throws Exception{return operation.call();}
            protected void done(){
                busy=false;if(disposed){try{Object value=get();if(value instanceof AutoCloseable resource)resource.close();}catch(Exception ignored){}return;}
                try{success.accept(get());}catch(Exception e){Throwable cause=e.getCause()==null?e:e.getCause();analysis.restoreSelection();status.setText("操作失败："+cause.getMessage());}
                controls();
            }
        }.execute();
    }
    private void refresh(){
        if(session==null)return;String token=session.token();AccountClient client=accountClient;
        task(()->client.dashboard(token),data->{displayDashboard(data);status.setText("资料已更新 · 战绩显示最近 50 场");});
    }
    private void selectTitle(String code){
        if(session==null)return;if(connection!=null){status.setText("请先断开房间，再更换称号");return;}
        String token=session.token();AccountClient client=accountClient;
        task(()->{client.selectTitle(token,code);return client.dashboard(token);},data->{displayDashboard(data);status.setText("称号已保存，下次加入对局时显示");});
    }
    private void showPlayerMenu(){
        JPopupMenu menu=new JPopupMenu();JMenuItem profile=new JMenuItem("个人档案");profile.addActionListener(e->tabs.setSelectedIndex(1));menu.add(profile);
        for(JButton action:new JButton[]{refresh,logout}){JMenuItem item=new JMenuItem(action.getText());item.setEnabled(action.isEnabled());item.addActionListener(e->action.doClick(0));menu.add(item);}menu.show(playerEntry,0,playerEntry.getHeight());
    }
    private void displayDashboard(Dashboard data){
        if(dashboard!=null&&dashboard.profile().username().equals(data.profile().username())&&data.profile().level()>dashboard.profile().level())audio.levelUp();shop.show(data);growth.observe(data);result.data(data);dashboard=data;profiles.show(data);String first=analysis.setMatches(data.history());
        if(finalSnapshot!=null&&data.history().stream().anyMatch(h->h.id().equals(currentMatch)))SwingUtilities.invokeLater(()->{if(!busy&&session!=null){String id=currentMatch;task(()->accountClient.report(session.token(),id),r->{if(currentMatch.equals(id)){result.report(r);analysis.showReport(r);if(reviewRequested){reviewRequested=false;tabs.setSelectedComponent(analysis);}}});}});
        else if(first!=null)SwingUtilities.invokeLater(()->loadLatestReport(data.history()));
    }
    private void loadLatestReport(java.util.List<History> history){
        if(session==null||busy||analysis.report()!=null)return;String token=session.token();AccountClient client=accountClient;
        task(()->{for(History h:history)if(!h.result().equals("VOID")){try{return client.report(token,h.id());}catch(java.io.IOException error){if(error.getMessage()==null||!error.getMessage().contains("详细分析数据"))throw error;}}return null;},data->{if(data!=null)analysis.showReport(data);});
    }
    private void shopAction(String[] request){if(session==null){showLogin();return;}if(busy)return;String token=session.token();AccountClient client=accountClient;task(()->{if(request[0].equals("BUY"))client.purchase(token,request[1],request[2]);else if(request[0].equals("EQUIP"))client.equip(token,request[1],request[2]);return client.dashboard(token);},data->{displayDashboard(data);audio.shopFeedback(request[0].equals("BUY"));status.setText("装备资料已更新");});}
    private void logout(){
        growth.clear();
        if(session==null||connection!=null)return;String token=session.token();AccountClient client=accountClient;
        task(()->{try{client.logout(token);}catch(java.io.IOException ignored){}return true;},ignored->{session=null;accountClient=null;dashboard=null;shop.show(null);profiles.clear();analysis.clear();tabs.setSelectedIndex(0);status.setText("已退出账号");});
    }
    private void cast(int slot){if(connection!=null&&tabs.getSelectedIndex()==0)connection.send("CAST "+slot);}
    private void move(String direction){if(connection!=null&&tabs.getSelectedIndex()==0)connection.send("MOVE "+direction);}
    private void connect(String request){
        if(connection!=null||session==null||busy)return;
        if(request.startsWith("JOIN ")&&!request.substring(5).matches("[A-Za-z0-9]{6}")){status.setText("请输入六位房间号");return;}
        final int targetPort;try{targetPort=targetPort();}catch(IllegalArgumentException e){status.setText("请输入有效端口");return;}
        String address=host.getText().trim(),token=session.token();
        task(()->new GameConnection(address,targetPort,request,token),c->{
            connection=c;room.setText(c.room());ready.setText("锁定技能 · 准备出发");ready.setEnabled(true);leave.setEnabled(true);resultRefreshed=false;lastStatus="WAITING";
            status.setText(request.equals("MATCH")?"已进入竞技匹配 · 等待对手，选择技能并准备":"已进入好友房间 · 不计 Elo，选择技能并准备");
            tabs.setSelectedIndex(0);view.setFocusable(true);view.requestFocusInWindow();
            watch(c);
        });
    }
    private void watch(GameConnection c){
            c.start(s->SwingUtilities.invokeLater(()->{
                if(connection!=c)return;if(!currentMatch.equals(s.matchId())){currentMatch=s.matchId();reviewRequested=false;finalSnapshot=null;result.stop();resultRefreshed=false;loadout.locked(false);ready.setEnabled(true);ready.setText("锁定技能 · 准备出发");view.clearEffects();}try{if(!s.mapData().isEmpty())mapPanel.showMap(territory.core.MapDefinition.decode(s.mapData()),c.seat()==0&&!s.ranked()&&s.status().equals("WAITING")&&ready.isEnabled()&&!PreparationPanel.isReady(s,1),s.ranked()?"竞技战场由服务端分配":c.seat()!=0?"由房主配置战场":!ready.isEnabled()||PreparationPanel.isReady(s,1)?"已有玩家准备 · 战场配置已锁定":"双方未准备时可配置战场");}catch(java.io.IOException invalid){status.setText("地图数据无效");}view.show(s,c.seat());audio.observe(s,c.seat());
                lastStatus=s.status();preparation.showSnapshot(s,c.seat(),dashboard);
                boolean playing=lastStatus.equals("RUNNING")||lastStatus.equals("RECONNECTING");
                boolean countdown=lastStatus.equals("COUNTDOWN");if(lastStatus.equals("FINISHED")){if(finalSnapshot==null)result.baseline(dashboard);finalSnapshot=s;result.showResult(s,c.seat());showPlay("RESULT");}else showPlay(playing||countdown?"BATTLE":"PREP");for(int i=1;i<tabs.getTabCount();i++)tabs.setEnabledAt(i,!playing&&!countdown);if(lastStatus.equals("FINISHED"))navigation.setVisible(true);updateNavigation();
                if(s.status().equals("FINISHED")&&s.message().contains("已保存")&&!resultRefreshed&&!busy){resultRefreshed=true;refresh();}
            }),reason->SwingUtilities.invokeLater(()->{
                if(connection==c){
                    connection=null;ready.setEnabled(false);
                    if(lastStatus.equals("RUNNING")||lastStatus.equals("RECONNECTING"))beginReconnect(c.room());
                    else{loadout.locked(false);controls();status.setText(reason);}
                }
            }));
    }
    private void beginReconnect(String code){
        reconnecting=true;resumeCode=code;reconnectUntil=System.nanoTime()+15_000_000_000L;status.setText("连接中断，正在尝试恢复对局……");controls();
        reconnectTimer=new javax.swing.Timer(1000,e->tryResume());reconnectTimer.start();tryResume();
    }
    private void stopReconnect(String message){reconnecting=false;if(reconnectTimer!=null)reconnectTimer.stop();loadout.locked(false);controls();status.setText(message);}
    private void tryResume(){
        if(!reconnecting||resumeAttempt||session==null||disposed)return;
        if(System.nanoTime()>=reconnectUntil){stopReconnect("重连超时，请刷新战绩查看结算");return;}
        resumeAttempt=true;String address=host.getText().trim(),token=session.token(),code=resumeCode;int target=targetPort();
        new SwingWorker<GameConnection,Void>(){
            protected GameConnection doInBackground()throws Exception{return new GameConnection(address,target,"RESUME "+code,token);}
            protected void done(){
                resumeAttempt=false;
                try{
                    GameConnection c=get();if(!reconnecting||disposed){c.close();return;}
                    reconnecting=false;if(reconnectTimer!=null)reconnectTimer.stop();connection=c;lastStatus="RUNNING";loadout.locked(true);ready.setEnabled(false);watch(c);controls();status.setText("重连成功，原有领地、能源和技能状态已恢复");
                }catch(Exception e){String reason=(e.getCause()==null?e:e.getCause()).getMessage();
                    if(reason!=null&&(reason.contains("结束")||reason.contains("不存在")||reason.contains("失效")))stopReconnect("无法恢复："+reason);
                }
            }
        }.execute();
    }
    private void disconnect(){
        view.clearEffects();result.stop();
        for(int i=1;i<tabs.getTabCount();i++)tabs.setEnabledAt(i,true);
        if(reconnecting)stopReconnect("已取消重连，超时后判负");
        if(connection!=null){GameConnection c=connection;connection=null;c.close();}
        ready.setEnabled(false);loadout.locked(false);controls();status.setText("已断开房间 · 已开始的对局退出将判负，稍后刷新战绩");
    }
    private void loadReport(String id){if(session==null)return;if(analysis.report()!=null&&analysis.report().id().equals(id)){tabs.setSelectedComponent(analysis);return;}String token=session.token();task(()->accountClient.report(token,id),data->{analysis.showReport(data);tabs.setSelectedComponent(analysis);status.setText("已读取服务端战报");});}
    private Path choose(String extension){
        JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("territory-report."+extension));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return null;Path path=chooser.getSelectedFile().toPath();
        if(!path.toString().toLowerCase(Locale.ROOT).endsWith("."+extension))path=Path.of(path+"."+extension);
        if(java.nio.file.Files.exists(path)&&JOptionPane.showConfirmDialog(this,"文件已存在，是否覆盖？","导出",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return null;return path;
    }
    private void exportReport(String extension){MatchReport report=analysis.report();if(report==null||busy)return;Path path=choose(extension);if(path==null)return;
        task(()->{if(extension.equals("pdf"))ReportFiles.pdf(path,report);else ReportFiles.word(path,report);return path;},p->status.setText("战报已导出："+p));}
    private void exportHistory(){if(dashboard==null||busy){status.setText("请先登录并刷新资料");return;}Path path=choose("xlsx");if(path==null)return;Dashboard data=dashboard;
        task(()->{ReportFiles.excel(path,data);return path;},p->status.setText("历史战绩已导出："+p));}
    private void readLocal(){if(busy)return;JFileChooser chooser=new JFileChooser();chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Word / PDF / Excel","docx","pdf","xlsx"));if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path path=chooser.getSelectedFile().toPath();task(()->ReportFiles.read(path),text->{JTextArea preview=new JTextArea(text,28,90);preview.setEditable(false);preview.setLineWrap(true);preview.setWrapStyleWord(true);JOptionPane.showMessageDialog(this,new JScrollPane(preview),"本地只读预览 · "+path.getFileName(),JOptionPane.INFORMATION_MESSAGE);status.setText("文件已读取，未修改任何账号数据");});}
    @Override public void close(){disposed=true;shop.stop();result.stop();growth.clear();disconnect();audio.close();}
    public static void main(String[] args){SwingUtilities.invokeLater(()->{
        NetworkApp panel=new NetworkApp();JFrame frame=new JFrame("领地争夺战 · 在线大厅");
        frame.setContentPane(panel);frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setIconImages(BrandIcon.windowIcons());frame.setMinimumSize(new Dimension(960,720));frame.pack();frame.setLocationByPlatform(true);
        frame.addWindowListener(new WindowAdapter(){@Override public void windowClosed(WindowEvent e){panel.close();}});frame.setVisible(true);
    });}
}
