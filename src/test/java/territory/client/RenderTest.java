package territory.client;

import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public final class RenderTest {
    private static void layout(java.awt.Container component){component.invalidate();component.doLayout();for(var child:component.getComponents())if(child instanceof java.awt.Container c)layout(c);}
    private static GameMenus menus(java.awt.Container root){for(var child:root.getComponents()){if(child instanceof GameMenus m)return m;if(child instanceof java.awt.Container c){GameMenus found=menus(c);if(found!=null)return found;}}return null;}
    private static void renderMenu(JComponent panel,String file){
        panel.setSize(640,460);layout(panel);BufferedImage image=new BufferedImage(640,460,BufferedImage.TYPE_INT_RGB);var graphics=image.createGraphics();panel.paint(graphics);graphics.dispose();
        try{ImageIO.write(image,"png",new File("build/"+file+".png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            PrototypeApp panel=new PrototypeApp();panel.frameTimer.stop();
            for(int[] size:new int[][]{{1160,960},{900,760}}) {
                panel.setSize(size[0],size[1]);layout(panel);
                BufferedImage image=new BufferedImage(size[0],size[1],BufferedImage.TYPE_INT_RGB);
                var graphics=image.createGraphics();panel.paint(graphics);graphics.dispose();
                try { ImageIO.write(image,"png",new File("build/prototype-"+size[0]+".png")); }
                catch(java.io.IOException e) { throw new RuntimeException(e); }
            }
            BattleView view=new BattleView();view.setSize(1080,760);
            view.show(territory.net.Snapshot.from("ABC123","WAITING","等待双方准备 · 蓝方 未准备 / 橙方 未准备",new territory.core.GameEngine()),0);
            BufferedImage image=new BufferedImage(1080,760,BufferedImage.TYPE_INT_RGB);
            var graphics=image.createGraphics();view.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/network-preview.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            var game=new territory.core.GameEngine(new java.util.Random(3));game.update(15);game.cast(territory.core.Owner.BLUE,1);
            view.show(territory.net.Snapshot.from("ABC123","RUNNING","战术系统预览 · 轨迹护盾与补给",game),0);
            image=new BufferedImage(1080,760,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();view.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/tactics-preview.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            NetworkApp network=new NetworkApp();network.setSize(1100,900);layout(network);
            image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/network-form.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            GameMenus menu=menus(network);renderMenu(menu.help,"game-instructions");renderMenu(menu.settings,"game-settings");menu.settings.setSelectedIndex(1);renderMenu(menu.settings,"server-settings");menu.settings.setSelectedIndex(0);
            network.previewScreen();layout(network);image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/game-lobby.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            network.showPlay("PREP");layout(network);image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/game-preparation.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            network.showPlay("HOME");
            var profile=new territory.account.AccountData.Profile("DemoPlayer",1232,"黄金",12,7,1,4,15,"FIRST_WIN",java.util.List.of("FIRST_MATCH","FIRST_WIN","TACTICIAN"));
            var history=new territory.account.AccountData.History("demo","2026-11-30T08:30:00Z","Opponent","竞技匹配","WIN",1300,800,2,1,3,16,"时间结束");
            var leader=new territory.account.AccountData.Leader(1,"DemoPlayer",1232,"黄金",12,7,"FIRST_WIN");
            network.profiles.show(new territory.account.AccountData.Dashboard(profile,java.util.List.of(history),java.util.List.of(leader)));
            for(int index=1;index<network.tabs.getTabCount();index++){
                network.tabs.setSelectedIndex(index);layout(network);image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);
                graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
                try{ImageIO.write(image,"png",new File("build/account-tab-"+index+".png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            }
            network.analysis.showReport(territory.analysis.AnalysisTest.example());network.tabs.setSelectedComponent(network.analysis);layout(network);
            image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
            try{ImageIO.write(image,"png",new File("build/analysis-screen.png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            for(int sub=1;sub<3;sub++){
                network.analysis.details.setSelectedIndex(sub);layout(network);image=new BufferedImage(1100,900,BufferedImage.TYPE_INT_RGB);graphics=image.createGraphics();network.paint(graphics);graphics.dispose();
                try{ImageIO.write(image,"png",new File("build/analysis-detail-"+sub+".png"));}catch(java.io.IOException e){throw new RuntimeException(e);}
            }
        });

        System.out.println("PASS: Swing rendering at default and minimum sizes");
    }
}
