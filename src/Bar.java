package local.origin.enhance;
import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.Display;
import java.io.*;
import java.nio.*;
import java.util.Arrays;

/** X200 Pro only. Receive input passively. Never inject, grab or forward touchscreen data. */
public final class Bar extends Binder {
 static final String PKG=Flavor.PKG;
 private final Handler main=new Handler(Looper.getMainLooper());
 { retireOlder(); }
 /** A Shizuku restart can leave earlier helpers running, and each would react to the same keys. */
 private static void retireOlder(){
  File[] all=new File("/proc").listFiles();if(all==null)return;
  for(File d:all){
   if(!d.getName().matches("[0-9]+"))continue;
   int pid=Integer.parseInt(d.getName());if(pid==android.os.Process.myPid())continue;
   try(FileInputStream f=new FileInputStream(new File(d,"cmdline"))){
    byte[] b=new byte[128];int n=f.read(b);if(n<=0)continue;
    String name=new String(b,0,n);int end=name.indexOf(0);if(end>=0)name=name.substring(0,end);
    if(name.equals(PKG+":homebar"))android.os.Process.killProcess(pid);
   }catch(IOException ignored){}
  }
 }
 private Context ctx;
 private volatile boolean active;
 private PowerKeys power;
 private FileInputStream touch;
 private volatile int delay=520;
 private int slot,contacts,x=-1,y=-1,ox,oy;
 private long start;
 private boolean begin,tracking;
 private final Object lock=new Object();
 private final Runnable hold=()->{
  synchronized(lock){
   if(!active||!tracking||contacts!=1)return;
   tracking=false;
  }
  if(SystemClock.uptimeMillis()-start<delay+180 && available() && active)Behind.search();
 };
 private Context context() throws Exception {
  if(ctx==null){
   Class<?> c=Class.forName("android.app.ActivityThread");
   Object thread=c.getMethod("currentActivityThread").invoke(null);
   Context system=(Context)c.getMethod("getSystemContext").invoke(thread);
   ctx=system.createPackageContext("com.android.shell",0);
   // On Android 17 the first request for this service fails in a shell process; later ones work.
   try{ctx.getSystemService(KeyguardManager.class);}catch(RuntimeException ignored){}
  }
  return ctx;
 }
 static final String GOOGLE="com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService";
 static String secure(String... args)throws Exception{
  String[] cmd=new String[args.length+1];cmd[0]="/system/bin/settings";System.arraycopy(args,0,cmd,1,args.length);
  java.lang.Process p=new ProcessBuilder(cmd).start();
  try(BufferedReader br=new BufferedReader(new InputStreamReader(p.getInputStream()))){String s=br.readLine();p.waitFor();return s==null||s.equals("null")?"":s.trim();}
 }
 // Google can be the chosen assistant while the OS has no voice interaction service; both gestures then do nothing.
 private static String assistant(boolean repair)throws Exception{
  if(!secure("get","secure","voice_interaction_service").isEmpty())return "ok";
  if(!GOOGLE.equals(secure("get","secure","assistant")))return "other";
  if(!repair)return "blank";
  // OriginOS silently drops "settings put" from shell; the provider itself accepts the write.
  new ProcessBuilder("/system/bin/content","insert","--uri","content://settings/secure","--bind","name:s:voice_interaction_service","--bind","value:s:"+GOOGLE).redirectErrorStream(true).redirectOutput(new File("/dev/null")).start().waitFor();
  return GOOGLE.equals(secure("get","secure","voice_interaction_service"))?"ok":"failed";
 }
 private boolean available(){
  try{
   Display d=ctx.getSystemService(DisplayManager.class).getDisplay(0);
   android.graphics.Point size=new android.graphics.Point();
   d.getRealSize(size);
   if(d.getRotation()!=0 || size.x!=1260 || size.y!=2800)return deny("rotation or size "+size);
   if(!ctx.getSystemService(PowerManager.class).isInteractive())return deny("display off");
   if(ctx.getSystemService(KeyguardManager.class).isKeyguardLocked())return deny("keyguard");
   if(!ctx.getPackageManager().getApplicationInfo(PKG,0).enabled)return deny("disabled");
   return stockOff();
  }catch(Exception e){android.util.Log.e("OEState","preflight",e);return false;}
 }
 private boolean stockOff(){
  try{
   int mode=-1;
   java.lang.Process query=new ProcessBuilder("/system/bin/settings","get","global","system_navigation_wake_up_switch").start();
   try(BufferedReader br=new BufferedReader(new InputStreamReader(query.getInputStream()))){if("0".equals(br.readLine()))mode=0;}
   if(mode!=0)return deny("wakeup="+mode);
   return true;
  }catch(Exception e){android.util.Log.e("OEState","preflight",e);return false;}
 }
 private boolean deny(String reason){android.util.Log.w("OEState",reason);return false;} private void cancel(){if(tracking){tracking=false;main.removeCallbacks(hold);}}
 private void receive(int type,int code,int v){
  if(type==3){
   if(code==47){slot=v;return;}
   if(slot<0||slot>30){cancel();return;}
   if(code==57){
    if(v>=0)contacts|=1<<slot;else contacts&=~(1<<slot);
    cancel();begin=slot==0&&v>=0&&contacts==1;
   }
   if(slot==0){if(code==53)x=v; if(code==54)y=v;}
  }else if(type==0&&code==3){cancel();contacts=0;begin=false;x=y=-1;}
  else if(type==0&&code==0){
   if(begin){
    begin=false;
    if(contacts==1&&x>=4550&&x<=8050&&y>=27370&&y<28000){
     ox=x;oy=y;tracking=true;start=SystemClock.uptimeMillis();main.postDelayed(hold,delay);
    }
   }
   if(tracking&&Math.hypot(x-ox,y-oy)>320)cancel();
  }
 }
 private void read(FileInputStream f){
  byte[] data=new byte[24*64];
  ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.nativeOrder());
  try(FileInputStream input=f){
   while(active&&touch==f){
    int n=input.read(data);
    if(n<=0||n%24!=0)break;
    synchronized(lock){
     for(int i=0;i<n&&active;i+=24)receive(b.getShort(i+16),b.getShort(i+18),b.getInt(i+20));
    }
    Arrays.fill(data,(byte)0);
   }
  }catch(IOException ignored){}finally{Arrays.fill(data,(byte)0);synchronized(this){if(touch==f){active=false;touch=null;}}}
 }
 private void enable(int ms)throws Exception{
  if(ms<350||ms>1200)throw new IllegalArgumentException();
  delay=ms;
  if(active)return;
  if(!stockOff())throw new IllegalStateException("小Vのホームバー起動をオフにしてください");
  if(!OriginState.supported())throw new IllegalStateException("対応端末を確認してください");
  java.lang.Process info=new ProcessBuilder("/system/bin/getevent","-pl").redirectErrorStream(true).start();
  String path=null,device=null,line;
  boolean xok=false,yok=false,ts=false;
  try(BufferedReader br=new BufferedReader(new InputStreamReader(info.getInputStream()))){
   while((line=br.readLine())!=null){
    if(line.startsWith("add device")){path=line.substring(line.lastIndexOf(' ')+1);ts=false;xok=yok=false;}
    if(line.contains("name:")&&line.contains("\"vivo_ts\""))ts=true;
    if(ts&&line.contains("ABS_MT_POSITION_X")&&line.contains("max 12599,"))xok=true;
    if(ts&&line.contains("ABS_MT_POSITION_Y")&&line.contains("max 27999,"))yok=true;
    if(ts&&xok&&yok)device=path;
   }
  }
  if(device!=null&&device.matches("/dev/input/event[0-9]+")){
   FileInputStream f=new FileInputStream(device);
   touch=f;active=true;new Thread(()->read(f),"HomeBar").start();return;
  }  throw new IllegalStateException("vivo_ts を確認できません");
 }
 private FrameWatch frames;
 private final Object uiLock=new Object();
 public boolean onTransact(int code,Parcel in,Parcel out,int flags)throws RemoteException {
  if(code!=11&&code!=12)return regular(code,in,out,flags);
  in.enforceInterface(PKG);
  int caller=Binder.getCallingUid();
  long identity=Binder.clearCallingIdentity();
  try{
   Context c;
   synchronized(this){c=context();}
   if(c.getPackageManager().getApplicationInfo(PKG,0).uid!=caller)throw new SecurityException();
   synchronized(uiLock){
    if(code==12)OriginUi.runBatch(c,in,out);
    else new OriginUi(c,in).run(in,out);
   }
  }catch(Exception|LinkageError e){
   String msg=e.getMessage();
   out.writeException(new IllegalStateException(msg!=null&&!msg.isEmpty()?msg:"設定操作を中断しました"));
  }
  finally{Binder.restoreCallingIdentity(identity);}
  return true;
 }
 private synchronized boolean regular(int code,Parcel in,Parcel out,int flags)throws RemoteException {
  if(code==16777115){System.exit(0);return true;}
  if((code<1||code>10)&&code!=13&&code!=14)return super.onTransact(code,in,out,flags);
  in.enforceInterface(PKG);
  int caller=Binder.getCallingUid();
  long id=Binder.clearCallingIdentity();
  try{
   if(context().getPackageManager().getApplicationInfo(PKG,0).uid!=caller)throw new SecurityException();
   if(code==10){
    int mode=in.readInt();
    String value=assistant(mode==1);
    out.writeNoException();out.writeString(value);return true;
   }
   if(code==14){
    if(frames==null)frames=new FrameWatch(context());
    frames.set(in.readString());out.writeNoException();return true;
   }
   if(code==13){
    String value=Frame.run(in.readInt(),in.readInt(),in.readInt());
    out.writeNoException();out.writeString(value);return true;
   }
   if(code==9){
    String value=Player.run(context(),in.readInt());
    out.writeNoException();out.writeString(value);return true;
   }
   if(code==7){
    out.writeNoException();
    out.writeString(OriginState.read(context(),"bg_start_up_apps"));
    out.writeString(OriginState.read(context(),"start_bg_activity"));
    return true;
   }
   if(code==2)enable(in.readInt());
   if(code==3){active=false;main.removeCallbacks(hold);if(touch!=null){touch.close();touch=null;}}
   if(code==5){
    if(power==null)power=new PowerKeys(ctx);
    try{power.start(in.readInt());}catch(IOException e){throw new IllegalStateException("電源キーを確認できません");}
   }
   if(code==6&&power!=null){power.disableGemini();if(!power.hasVolume())power=null;}
   if(code==8){
    if(power==null)power=new PowerKeys(ctx);
    power.configure(in.createIntArray());
    if(power.state()==0&&!power.hasVolume())power=null;
   }
   if(code==4){
    main.postDelayed(()->{
     try{
      if(ctx.getSystemService(PowerManager.class).isInteractive()&&!ctx.getSystemService(KeyguardManager.class).isKeyguardLocked())
       new ProcessBuilder("/system/bin/input","keyevent","219").start();
     }catch(Exception ignored){}
    },400);
   }
   out.writeNoException();out.writeInt(active?delay:0);out.writeInt(power==null?0:power.state());out.writeInt(power!=null&&power.hasVolume()?1:0);
  }catch(Exception e){out.writeException(new IllegalStateException(e.getMessage()));}
  finally{Binder.restoreCallingIdentity(id);}
  return true;
 }
}



