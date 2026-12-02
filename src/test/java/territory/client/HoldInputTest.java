package territory.client;
import javax.swing.*;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
public final class HoldInputTest {
    public static void main(String[] args)throws Exception{
        AtomicInteger casts=new AtomicInteger();JPanel panel=new JPanel();KeyboardControls[] input=new KeyboardControls[1];
        SwingUtilities.invokeAndWait(()->{input[0]=new KeyboardControls(panel,Map.of(KeyEvent.VK_SPACE,casts::incrementAndGet));input[0].handle(new KeyEvent(panel,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_SPACE,' '));if(casts.get()!=0)throw new AssertionError("Hold threshold ignored");});
        Thread.sleep(500);SwingUtilities.invokeAndWait(()->input[0].handle(new KeyEvent(panel,KeyEvent.KEY_RELEASED,2,0,KeyEvent.VK_SPACE,' ')));int stopped=casts.get();if(stopped==0)throw new AssertionError("Held input never triggered");Thread.sleep(200);if(casts.get()!=stopped)throw new AssertionError("Release did not stop input");System.out.println("PASS: hold threshold, sustained input and release");
    }
}
