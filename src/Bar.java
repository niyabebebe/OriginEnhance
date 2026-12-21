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
 static final String PKG="local.origin.enhance";
 private final Handler main=new Handler(Looper.getMainLooper());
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
  if(SystemClock.uptimeMillis()-start<delay+180 && available() && active)Circle.invoke();
 };
 private Context context() throws Exception {
  if(ctx==null){
   Class<?> c=Class.forName("android.app.ActivityThread");
   Object thread=c.getMethod("currentActivityThread").invoke(null);
   Context system=(Context)c.getMethod("getSystemContext").invoke(thread);
   ctx=system.createPackageContext("com.android.shell",0);
  }
  return ctx;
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
  if(!available())throw new IllegalStateException("縦画面・ロック解除・小Vのホームバー起動オフを確認してください");
  if(!Build.MODEL.equals("V2405A")||Build.VERSION.SDK_INT!=36)throw new IllegalStateException("対応端末を確認してください");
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
 public synchronized boolean onTransact(int code,Parcel in,Parcel out,int flags)throws RemoteException {
  if(code==16777115){System.exit(0);return true;}
  if(code<1||code>6)return super.onTransact(code,in,out,flags);
  in.enforceInterface(PKG);
  int caller=Binder.getCallingUid();
  long id=Binder.clearCallingIdentity();
  try{
   if(context().getPackageManager().getApplicationInfo(PKG,0).uid!=caller)throw new SecurityException();
   if(code==2)enable(in.readInt());
   if(code==3){active=false;main.removeCallbacks(hold);if(touch!=null){touch.close();touch=null;}}
   if(code==5){
    if(power==null)power=new PowerKeys(ctx);
    try{power.start(in.readInt());}catch(IOException e){throw new IllegalStateException("電源キーを確認できません");}
   }
   if(code==6&&power!=null){power.stop();power=null;}
   if(code==4){
    main.postDelayed(()->{
     try{
      if(ctx.getSystemService(PowerManager.class).isInteractive()&&!ctx.getSystemService(KeyguardManager.class).isKeyguardLocked())
       new ProcessBuilder("/system/bin/input","keyevent","219").start();
     }catch(Exception ignored){}
    },400);
   }
   out.writeNoException();out.writeInt(active?delay:0);out.writeInt(power==null?0:power.state());
  }catch(Exception e){out.writeException(new IllegalStateException(e.getMessage()));}
  finally{Binder.restoreCallingIdentity(id);}
  return true;
 }
}



