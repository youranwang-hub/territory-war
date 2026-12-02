package territory.client;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.util.*;

public final class InputTest {
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            JPanel panel=new JPanel();Set<Integer> seen=new HashSet<>();Map<Integer,Runnable> actions=new HashMap<>();
            for(int code:new int[]{KeyEvent.VK_W,KeyEvent.VK_A,KeyEvent.VK_S,KeyEvent.VK_D,KeyEvent.VK_UP,KeyEvent.VK_DOWN,KeyEvent.VK_LEFT,KeyEvent.VK_RIGHT})actions.put(code,()->seen.add(code));
            KeyboardControls controls=new KeyboardControls(panel,actions);
            for(int code:actions.keySet())for(int modifiers:new int[]{0,KeyEvent.SHIFT_DOWN_MASK}) {
                KeyEvent event=new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,modifiers,code,Character.toLowerCase((char)code));
                if(!controls.handle(event)||!event.isConsumed())throw new AssertionError("Physical key not handled: "+code);
            }
            if(seen.size()!=8)throw new AssertionError("Missing direction input");
            if(controls.handle(new KeyEvent(panel,KeyEvent.KEY_RELEASED,1,0,KeyEvent.VK_W,'w')))throw new AssertionError("Release should not steer");
            if(controls.handle(new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,KeyEvent.CTRL_DOWN_MASK,KeyEvent.VK_W,'w')))throw new AssertionError("Shortcut intercepted");
            int[] casts={0};KeyboardControls skills=new KeyboardControls(panel,Map.of(KeyEvent.VK_Q,()->casts[0]++));
            skills.handle(new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_Q,'q'));
            skills.handle(new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_Q,'q'));
            if(casts[0]!=1)throw new AssertionError("Key repeat casts twice");
            skills.handle(new KeyEvent(panel,KeyEvent.KEY_RELEASED,1,0,KeyEvent.VK_Q,'q'));
            skills.handle(new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_Q,'q'));
            if(casts[0]!=2)throw new AssertionError("Released skill cannot be recast");
        });
        System.out.println("PASS: physical WASD and arrows, lowercase characters, Shift, releases and Ctrl shortcuts");
    }
}
