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
  gate.threshold=ms;gate.cancel();
  if(running)return;
  if(!"V2405A".equals(Build.MODEL)||!unlocked())throw new IllegalStateException("画面ロックを解除してください");
  if(conflict())throw new IllegalStateException("PowerGemini を停止してください");
  if(!contains("1","/system/bin/settings","get","system","vivo_jovi_power_wakeup_switch"))throw new IllegalStateException("小Vの電源キー起動をオンにしてください");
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
  running=false;gate.cancel();queue.removeCallbacksAndMessages(null);
  for(FileInputStream f:streams)if(f!=null)try{f.close();}catch(IOException ignored){}
 }
 synchronized int state(){return running?gate.threshold:0;}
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
