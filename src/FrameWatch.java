package local.origin.enhance;

import android.content.Context;
import android.os.*;
import android.util.Log;
import java.lang.reflect.*;
import java.util.*;

/** Shizuku helper side: turns interpolation on while a chosen app is in front and off when it leaves. */
final class FrameWatch extends Binder {
 private static final String NAME="android.app.IProcessObserver",TAG="OEFrame";
 private static final long[] AGAIN={1500,4000,10000,20000};
 private final Context ctx;
 private final Handler h;
 private final int foreground,died;
 private Map<String,int[]> apps=new HashMap<>();
 private boolean registered;
 private int pid;
 private int[] rate;

 FrameWatch(Context c)throws Exception{
  ctx=c;
  Class<?> stub=Class.forName(NAME+"$Stub");
  foreground=code(stub,"TRANSACTION_onForegroundActivitiesChanged");
  died=code(stub,"TRANSACTION_onProcessDied");
  HandlerThread t=new HandlerThread("FrameWatch");t.start();h=new Handler(t.getLooper());
 }
 private static int code(Class<?> stub,String name)throws Exception{Field f=stub.getDeclaredField(name);f.setAccessible(true);return f.getInt(null);}

 /** "package=60:120;package=45:90". An empty text stops watching. */
 static Map<String,int[]> parse(String text){
  Map<String,int[]> out=new HashMap<>();
  for(String row:text.split(";")){
   String[] kv=row.split("=");if(kv.length!=2)continue;
   for(int[] r:Frame.RATES)if(kv[1].equals(r[0]+":"+r[1]))out.put(kv[0],r);
  }
  return out;
 }
 void set(String text)throws Exception{
  Map<String,int[]> next=parse(text);
  if(next.isEmpty()==registered)observe(!next.isEmpty());
  h.post(()->{apps=next;if(pid!=0)stop();});
 }
 private void observe(boolean on)throws Exception{
  Class<?> type=Class.forName(NAME);
  if(proxy==null)proxy=Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(p,m,a)->
   m.getName().equals("asBinder")?this:m.getName().equals("hashCode")?(Object)System.identityHashCode(p):m.getName().equals("equals")?(Object)(p==a[0]):null);
  Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
  Class.forName("android.app.IActivityManager").getMethod(on?"registerProcessObserver":"unregisterProcessObserver",type).invoke(am,proxy);
  registered=on;
 }
 private Object proxy;

 @Override protected boolean onTransact(int code,Parcel in,Parcel out,int flags)throws RemoteException{
  if(code!=foreground&&code!=died)return code>=FIRST_CALL_TRANSACTION&&code<=LAST_CALL_TRANSACTION||super.onTransact(code,in,out,flags);
  in.enforceInterface(NAME);
  int p=in.readInt(),uid=in.readInt();boolean front=code==foreground&&in.readInt()!=0;
  h.post(()->{if(front)start(p,uid);else if(p==pid)stop();});
  return true;
 }
 private void start(int p,int uid){
  int[] r=null;
  try{String[] names=ctx.getPackageManager().getPackagesForUid(uid);if(names!=null)for(String n:names)if(apps.containsKey(n))r=apps.get(n);}catch(RuntimeException e){Log.w(TAG,"uid "+uid,e);}
  if(r==null)return;
  h.removeCallbacksAndMessages(this);
  pid=p;rate=r;
  // The game panel writes its own "off" while a game starts, so write again after it.
  for(long wait:AGAIN)h.postAtTime(()->apply(p),this,SystemClock.uptimeMillis()+wait);
 }
 private void apply(int p){
  if(p!=pid)return;
  try{
   String want="1:3:"+p+":"+rate[0]+":"+rate[1];
   if(!want.equals(Bar.secure("get","system",Frame.KEY)))Frame.run(p,rate[0],rate[1]);
  }catch(Exception e){Log.w(TAG,"apply",e);}
 }
 private void stop(){
  int old=pid;pid=0;h.removeCallbacksAndMessages(this);
  try{if(Bar.secure("get","system",Frame.KEY).startsWith("1:3:"+old+":"))Frame.run(0,0,0);}catch(Exception e){Log.w(TAG,"stop",e);}
 }
}