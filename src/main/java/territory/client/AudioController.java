package territory.client;

import territory.net.Snapshot;
import javax.sound.sampled.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Original synthesized PCM music and effects, using Java Sound with no external assets. */
public final class AudioController implements AutoCloseable {
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"game-audio");t.setDaemon(true);return t;});
    private final Consumer<String> status;
    private Clip music,effect;
    private final java.util.Map<String,Clip> cache=new java.util.concurrent.ConcurrentHashMap<>();
    private volatile double effectsVolume=.3;
    private volatile boolean closed,musicEnabled,effectsEnabled=true;
    private volatile double volume=.3;
    private Snapshot previous;
    public AudioController(Consumer<String> status){this.status=status;submit(()->{for(String name:new String[]{"capture","death","skill","energy","finish","countdown","click","victory","defeat","level","purchase","equip"})cache.put(name,open(tone(name)));});}
    public static byte[] pcm(boolean melody){
        int rate=22050,length=melody?rate*8:rate/5;byte[] bytes=new byte[length*2];double[] notes={261.63,329.63,392,523.25,440,392,329.63,293.66,261.63,392,440,523.25,587.33,523.25,392,329.63};
        for(int i=0;i<length;i++){
            double t=(double)i/rate,local=melody?t%.5:t,freq=melody?notes[(int)(t*2)%notes.length]:660;
            double envelope=melody?Math.min(1,local/.02)*Math.max(0,1-local/.5):Math.exp(-18*t);
            double signal=.18*Math.sin(2*Math.PI*freq*t)*envelope;
            if(melody)signal+=.04*Math.sin(2*Math.PI*130.815*t);
            short sample=(short)(signal*32767);bytes[i*2]=(byte)sample;bytes[i*2+1]=(byte)(sample>>8);
        }return bytes;
    }
    public static void writeMusic(File file)throws IOException{
        byte[] bytes=pcm(true);AudioFormat format=new AudioFormat(22050,16,1,true,false);
        try(AudioInputStream in=new AudioInputStream(new ByteArrayInputStream(bytes),format,bytes.length/2)){AudioSystem.write(in,AudioFileFormat.Type.WAVE,file);}
    }
    public void shopFeedback(boolean purchase){play(purchase?"purchase":"equip");}
    public void levelUp(){play("level");}
    public void clicks(java.awt.Container root){for(java.awt.Component c:root.getComponents()){if(c instanceof javax.swing.JButton b)b.addActionListener(e->play("click"));if(c instanceof java.awt.Container child)clicks(child);}}
    public void music(boolean enabled){musicEnabled=enabled;submit(()->{
        if(music!=null){music.stop();music.close();music=null;}
        if(enabled){music=open(pcm(true));music.loop(Clip.LOOP_CONTINUOUSLY);status.accept("音乐播放中");}else status.accept("音乐关闭");
    });}
    public void effects(boolean enabled){effectsEnabled=enabled;}
    public void effectsVolume(double value){effectsVolume=Math.max(0,Math.min(1,value));submit(()->cache.values().forEach(this::gain));}
    private static byte[] tone(String name){byte[] bytes=pcm(false);double frequency=switch(name){case "purchase"->1040;case "equip"->780;case "level"->1320;case "victory"->980;case "defeat"->240;case "capture"->880;case "death"->180;case "energy"->1100;case "finish"->520;case "countdown"->440;default->700;};for(int i=0;i<bytes.length/2;i++){double t=i/22050.0;short sample=(short)(6000*Math.sin(2*Math.PI*(frequency+frequency*t)*t)*Math.exp(-18*t));bytes[i*2]=(byte)sample;bytes[i*2+1]=(byte)(sample>>8);}return bytes;}
    private void play(String name){if(!effectsEnabled)return;submit(()->{Clip c=cache.get(name);if(c!=null){c.stop();c.setFramePosition(0);gain(c);c.start();}});}
    public void volume(double value){volume=Math.max(0,Math.min(1,value));submit(()->{gain(music);gain(effect);});}
    private Clip open(byte[] bytes)throws LineUnavailableException{
        Clip clip=AudioSystem.getClip();try{clip.open(new AudioFormat(22050,16,1,true,false),bytes,0,bytes.length);gain(clip);return clip;}
        catch(LineUnavailableException|RuntimeException e){clip.close();throw e;}
    }
    private void gain(Clip clip){if(clip!=null&&clip.isControlSupported(FloatControl.Type.MASTER_GAIN)){
        FloatControl gain=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);double level=clip==music?volume:effectsVolume;gain.setValue(level<=0?gain.getMinimum():(float)Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),20*Math.log10(level))));
    }}
    private synchronized void submit(AudioTask task){if(closed)return;worker.execute(()->{if(closed)return;try{task.run();}catch(Exception e){status.accept("音频设备不可用，继续静音运行");}});}
    @FunctionalInterface private interface AudioTask{void run()throws Exception;}
    public void observe(Snapshot snapshot){observe(snapshot,-1);}
    public void observe(Snapshot snapshot,int seat){
        Snapshot old=previous;previous=snapshot;if(old==null||!old.room().equals(snapshot.room())||snapshot.remaining()>old.remaining()+.1)return;
        if(snapshot.status().equals("FINISHED")&&!old.status().equals("FINISHED")){play(seat<0||snapshot.outcome().equals("VOID")||snapshot.outcome().equals("DRAW")?"finish":snapshot.outcome().equals(seat==0?"BLUE":"ORANGE")?"victory":"defeat");return;}
        if(snapshot.status().equals("COUNTDOWN")&&snapshot.countdown()!=old.countdown())play("countdown");
        if(!snapshot.status().equals("RUNNING")||!old.status().equals("RUNNING"))return;
        int[] before=new int[3],after=new int[3];for(var c:old.cells())before[c.owner()]++;for(var c:snapshot.cells())after[c.owner()]++;if(after[1]>before[1]+3||after[2]>before[2]+3)play("capture");
        if(snapshot.nodes().size()+snapshot.supplies().size()<old.nodes().size()+old.supplies().size())play("energy");
        boolean cue=snapshot.blue().deaths()!=old.blue().deaths()||snapshot.orange().deaths()!=old.orange().deaths();
        for(int i=0;i<2;i++){
            if(snapshot.blue().abilities().size()==2&&old.blue().abilities().size()==2&&snapshot.blue().abilities().get(i).cooldown()>old.blue().abilities().get(i).cooldown()+.5)cue=true;
            if(snapshot.orange().abilities().size()==2&&old.orange().abilities().size()==2&&snapshot.orange().abilities().get(i).cooldown()>old.orange().abilities().get(i).cooldown()+.5)cue=true;
        }
        if(cue)play(snapshot.blue().deaths()!=old.blue().deaths()||snapshot.orange().deaths()!=old.orange().deaths()?"death":"skill");
    }
    @Override public synchronized void close(){if(closed)return;closed=true;worker.execute(()->{if(music!=null)music.close();cache.values().forEach(Clip::close);cache.clear();});worker.shutdown();}
}
