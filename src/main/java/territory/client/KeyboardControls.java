package territory.client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Physical key codes are handled before Swing's text/input-method processing. */
final class KeyboardControls implements KeyEventDispatcher {
    private final JComponent panel;
    private Map<Integer,Runnable> actions=Map.of();
    private final Set<Integer> held=new HashSet<>();
    private final javax.swing.Timer holdTimer=new javax.swing.Timer(100,e->{for(int key:new int[]{KeyEvent.VK_SPACE,KeyEvent.VK_SHIFT})if(held.contains(key)&&actions.containsKey(key))actions.get(key).run();}); private final java.beans.PropertyChangeListener focusReset=e->{held.clear();holdTimer.stop();};
    KeyboardControls(JComponent panel,Map<Integer,Runnable> actions) {
        this.panel=panel; this.actions=Map.copyOf(actions);
        panel.enableInputMethods(false);
        panel.setFocusable(true);
        for(int code:actions.keySet())for(int modifiers:new int[]{0,KeyEvent.SHIFT_DOWN_MASK})for(boolean released:new boolean[]{false,true}){
            String name="physical-"+code+"-"+modifiers+"-"+released;
            panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(code,modifiers,released),name);
            panel.getActionMap().put(name,new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent event){handle(new KeyEvent(panel,released?KeyEvent.KEY_RELEASED:KeyEvent.KEY_PRESSED,System.currentTimeMillis(),modifiers,code,KeyEvent.CHAR_UNDEFINED));}});
        }
        panel.addHierarchyListener(e->{
            if((e.getChangeFlags()&java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED)==0)return;
            KeyboardFocusManager manager=KeyboardFocusManager.getCurrentKeyboardFocusManager();
            manager.removeKeyEventDispatcher(this);
            manager.removePropertyChangeListener("focusedWindow",focusReset);
            if(panel.isDisplayable()) {manager.addKeyEventDispatcher(this);manager.addPropertyChangeListener("focusedWindow",focusReset);}else {held.clear();holdTimer.stop();}
        });
    }
    boolean handle(KeyEvent e) {
        if(e.getID()==KeyEvent.KEY_RELEASED){held.remove(e.getKeyCode());if(held.isEmpty())holdTimer.stop();return false;}
        if(e.getID()!=KeyEvent.KEY_PRESSED || e.isControlDown() || e.isAltDown() || e.isMetaDown()) return false;
        Runnable action=actions.get(e.getKeyCode());
        if(action==null) return false;
        if(Set.of(KeyEvent.VK_Q,KeyEvent.VK_E,KeyEvent.VK_U,KeyEvent.VK_O,KeyEvent.VK_SPACE,KeyEvent.VK_ENTER,KeyEvent.VK_ESCAPE,KeyEvent.VK_R).contains(e.getKeyCode())&&!held.add(e.getKeyCode())){
            e.consume();return true;
        }
        if(e.getKeyCode()==KeyEvent.VK_SPACE||e.getKeyCode()==KeyEvent.VK_SHIFT){held.add(e.getKeyCode());if(!holdTimer.isRunning()){holdTimer.setInitialDelay(250);holdTimer.start();}}else action.run();e.consume();return true;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if(e.getID()==KeyEvent.KEY_RELEASED){held.remove(e.getKeyCode());if(held.isEmpty())holdTimer.stop();}
        Window window=SwingUtilities.getWindowAncestor(panel);
        if(!panel.isShowing())return false;
        if(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof javax.swing.text.JTextComponent text && text.isShowing()) return false;
        return window!=null && window.isActive() && handle(e);
    }
}
