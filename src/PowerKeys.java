package local.origin.enhance;
import android.app.KeyguardManager;
import android.content.Context;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.nio.*;
import java.util.Locale;

/** Passive V2405A key observer in the existing Shizuku user service. */
final class PowerKeys {
 private final PowerGate gate=new PowerGate();
 private final Handler queue=new Handler(Looper.getMainLooper());
 private final FileInputStream[] streams=new FileInputStream[2];
 private final Context ctx;
 private volatile boolean running;
 private boolean gemini;
 private int[] actions=new int[5];
 private VolumeGate volume=new VolumeGate();
 // Slots 0 and 2 were the removed hold gestures; old settings may still carry values there.
 synchronized boolean hasVolume(){return running&&(actions[1]+actions[3]>0);}
 private static final int[] STREAMS={3,0,2,5,4};
 private int[] before;
 private int[] levels(){
  int[] v=new int[STREAMS.length];
  android.media.AudioManager a=ctx.getSystemService(android.media.AudioManager.class);
  for(int i=0;i<v.length;i++)try{v[i]=a.getStreamVolume(STREAMS[i]);}catch(RuntimeException e){v[i]=-1;}
  return v;
 }
 // Undo what the two presses did. Only streams that moved are written back.
 private void restore(int[] old){
  if(old==null)return;
  android.media.AudioManager a=ctx.getSystemService(android.media.AudioManager.class);
  int[] now=levels();int changed=0;
  for(int i=0;i<old.length;i++)if(old[i]>=0&&now[i]>=0&&old[i]!=now[i])
   try{a.setStreamVolume(STREAMS[i],old[i],0);changed++;}catch(RuntimeException e){Log.w("OEKeys","Volume restore refused "+STREAMS[i]);}
  Log.i("OEKeys","Volume restored "+changed);
 }
 synchronized void disableGemini(){gemini=false;gate.cancel();if(!hasVolume())stop();}
 synchronized void configure(int[] values)throws IOException{
  if(values==null||values.length!=5)throw new IllegalArgumentException();
  for(int i=0;i<5;i++)if(values[i]<0||values[i]>(i==4?1:5))throw new IllegalArgumentException();
  values[0]=values[2]=0;
  if(values[1]+values[3]>0)listen();
  actions=values;before=null;volume=new VolumeGate();
  if(!gemini&&!hasVolume())stop();
 }
 private void shortcut(int action,boolean asleep,int[] old){
  try{
   if(action<=3){
    if(!unlocked()&&(!asleep||ctx.getSystemService(PowerManager.class).isInteractive()))return;
    restore(old);
    new ProcessBuilder("/system/bin/input","keyevent",action==1?"85":action==2?"87":"88").start();
   }else if(unlocked()){
    restore(old);
    if(action==4)new ProcessBuilder("/system/bin/input","keyevent","219").start();
    else new ProcessBuilder("/system/bin/am","start","--user","0","-a","android.media.action.STILL_IMAGE_CAMERA","-p","com.android.camera").start();
   }
  }catch(Exception ignored){}
 }
 private volatile boolean suppressed;
 PowerKeys(Context c){ctx=c;}
 private boolean unlocked(){
  try{return ctx.getSystemService(PowerManager.class).isInteractive()&&!ctx.getSystemService(KeyguardManager.class).isKeyguardLocked();}
  catch(Exception e){return false;}
 }
 private static boolean contains(String needle,String... args)throws IOException{
  java.lang.Process p=new ProcessBuilder(args).redirectErrorStream(true).start();
  boolean found=false;
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))){
   String s;while((s=r.readLine())!=null)if(s.contains(needle))found=true;
  }
  return found;
 }
 private static boolean conflict()throws IOException{
  return contains("powergemini","/system/bin/ps","-A","-o","ARGS");
 }
 synchronized void start(int ms)throws IOException{
  if(ms<530||ms>1500)throw new IllegalArgumentException();
  if(!gemini&&!contains("1","/system/bin/settings","get","system","vivo_jovi_power_wakeup_switch"))throw new IllegalStateException("小Vの電源キー起動をオンにしてください");
  listen();gate.threshold=ms;gate.cancel();gemini=true;
 }
 private void listen()throws IOException{
  if(running)return;
  if(!"V2405A".equals(Build.MODEL)||!unlocked())throw new IllegalStateException("画面ロックを解除してください");
  if(conflict())throw new IllegalStateException("PowerGemini を停止してください");

  String[] paths=new String[2];
  java.lang.Process list=new ProcessBuilder("/system/bin/getevent","-pl").redirectErrorStream(true).start();
  try(BufferedReader br=new BufferedReader(new InputStreamReader(list.getInputStream()))){
   String s,path=null;
   while((s=br.readLine())!=null){
    if(s.startsWith("add device"))path=s.substring(s.lastIndexOf(' ')+1);
    if(s.contains("name:")&&s.contains("\"mtk-pmic-keys\""))paths[0]=path;
    if(s.contains("name:")&&s.contains("\"gpio-keys\""))paths[1]=path;
   }
  }
  try{
   for(int i=0;i<2;i++){
    if(paths[i]==null||!paths[i].matches("/dev/input/event[0-9]+"))throw new IOException("input");
    streams[i]=new FileInputStream(paths[i]);
   }
   running=true;
   for(FileInputStream f:streams)new Thread(()->read(f),"OEKeys").start();
  }catch(IOException e){stop();throw e;}
 }
 synchronized void stop(){
  running=false;gemini=false;actions=new int[5];gate.cancel();queue.removeCallbacksAndMessages(null);
  for(FileInputStream f:streams)if(f!=null)try{f.close();}catch(IOException ignored){}
 }
 synchronized int state(){return running&&gemini?gate.threshold:0;}
 private void read(FileInputStream f){
  byte[] buf=new byte[24*16];ByteBuffer b=ByteBuffer.wrap(buf).order(ByteOrder.nativeOrder());
  try{
   while(running){
    int n=f.read(buf);
    if(n<=0||n%24!=0)break;
    for(int i=0;i<n;i+=24){
     int type=b.getShort(i+16),key=b.getShort(i+18);
     if(type==0&&key==3)return;
     if(type==1&&(key==114||key==115||key==116))event(key,b.getInt(i+20),b.getLong(i)*1000+b.getLong(i+8)/1000);
    }
   }
  }catch(IOException ignored){}finally{stop();}
 }
 private synchronized void event(int key,int value,long time){
  if(!running)return;
  if(hasVolume()){
   // Levels as they were before the first press of a possible double press.
   if(key!=116&&value==1&&!volume.second(key,time))before=levels();
   int slot=volume.event(key,value,time);
   if(slot>=0&&actions[slot]!=0){
    int[] current=actions,old=before;before=null;
    queue.postDelayed(()->{synchronized(PowerKeys.this){if(running&&current==actions)shortcut(current[slot],current[4]!=0,old);}},60);
   }
  }
  if(!gemini)return;
  int id=gate.event(key,value,time,key==116&&value!=2&&unlocked());
  if(key==116&&value==1){
   suppressed=false;
   int held=id;
   if(held!=0){
    queue.postDelayed(()->{if(valid(held))try{if(conflict())stop();}catch(IOException e){stop();}},360);
    queue.postDelayed(()->suppress(held),527);
   }
  }
  if(id==0)return;
  long due=SystemClock.uptimeMillis()+gate.threshold;
  queue.postAtTime(()->dispatch(id,due),due);
 }
 private synchronized boolean valid(int id){return running&&gate.valid(id);}
 // The firmware starts AgentService even when all three background AppOps are ignored.
 private void suppress(int id){
  if(suppressed||!valid(id)||!unlocked())return;
  try{
   if(!contains("intent={act=com.vivo.intent.action.WAKEUP_AGENT_BY_POWER pkg=com.vivo.agent}",
      "/system/bin/dumpsys","activity","services","com.vivo.agent"))return;
   if(!valid(id)||!unlocked())return;
   try{
    Object am=android.app.ActivityManager.class.getMethod("getService").invoke(null);
    java.lang.reflect.Method stop=Class.forName("android.app.IActivityManager").getMethod("forceStopPackage",String.class,int.class);
    if(!valid(id)||!unlocked())return;
    stop.invoke(am,"com.vivo.agent",0);
    suppressed=true;
   }catch(ReflectiveOperationException ex){
    if(!valid(id)||!unlocked())return;
    suppressed=new ProcessBuilder("/system/bin/am","force-stop","--user","0","com.vivo.agent").start().waitFor()==0;
   }
   if(suppressed)Log.i("OEKeys","Power agent stopped");
  }catch(Exception ignored){}
 }
 private void dispatch(int id,long due){
  synchronized(this){if(!running||!gate.claim(id))return;}
  if(!valid(id)||!unlocked()||SystemClock.uptimeMillis()>due+200)return;
  try{
   if(conflict()){stop();return;}
   if(!suppressed)suppress(id);
   java.lang.Process w=new ProcessBuilder("/system/bin/dumpsys","window").start();
   boolean safe=false;
   try(BufferedReader br=new BufferedReader(new InputStreamReader(w.getInputStream()))){
    String s;
    while((s=br.readLine())!=null){
     if(!s.contains("mCurrentFocus="))continue;
     String t=s.toLowerCase(Locale.ROOT);
     safe=t.contains(" u0 ")&&t.contains("type=1}")&&!t.matches(".*(emergency|sos|incall|dialer|globalactions|systemui|keyguard|floatyactivity|powermenu|shutdown|com.vivo.agent/).*");
    }
   }
   if(!safe||!valid(id)||!unlocked()||SystemClock.uptimeMillis()>due+800)return;
   new ProcessBuilder("/system/bin/input","keyevent","219").start();
   Log.i("OEKeys","ASSIST requested");
  }catch(Exception e){Log.w("OEKeys","Skipped");}
 }
}
