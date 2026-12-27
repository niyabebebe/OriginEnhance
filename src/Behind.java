package local.origin.enhance;

import android.content.ComponentName;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Shizuku helper side. When the search opens while the finger is still on the gesture bar, OriginOS slips
 * the home screen between the search and the app, so Back would lead home. Puts the app back in between.
 */
final class Behind {
 private static final String GOOGLE="com.google.android.googlequicksearchbox";

 static void search(){
  Object app=null;
  try{app=tasks().get(0);if(home(app)||google(app)||mode(app)!=1)app=null;}catch(Exception|LinkageError e){Log.w("OriginEnhance","tasks",e);}
  if(!Circle.invoke()||app==null)return;
  Object from=app;
  new Thread(()->{
   try{
    for(int i=0;i<20;i++){
     Thread.sleep(150);
     List<?> now=tasks();
     if(now.size()<2||!google(now.get(0)))continue;
     int k=1;while(k<now.size()-1&&google(now.get(k)))k++;
     if(!home(now.get(k)))continue;
     boolean alive=false;for(Object t:now)alive|=id(t)==id(from);
     if(!alive)return;
     order(from,now.get(0));
    }
   }catch(Exception|LinkageError e){Log.w("OriginEnhance","order",e);}
  },"Behind").start();
 }
 private static void order(Object below,Object top)throws Exception{
  Class<?> type=Class.forName("android.window.WindowContainerTransaction");
  Object x=type.getConstructor().newInstance();
  Method m=type.getMethod("reorder",Class.forName("android.window.WindowContainerToken"),boolean.class);
  m.invoke(x,field(below,"token"),true);m.invoke(x,field(top,"token"),true);
  Class<?> organizer=Class.forName("android.window.WindowOrganizer");
  organizer.getMethod("applyTransaction",type).invoke(organizer.getConstructor().newInstance(),x);
 }
 private static List<?> tasks()throws Exception{
  Class<?> k=Class.forName("android.app.ActivityTaskManager");
  return (List<?>)k.getMethod("getTasks",int.class).invoke(k.getMethod("getInstance").invoke(null),6);
 }
 private static Object field(Object t,String name)throws Exception{return t.getClass().getField(name).get(t);}
 private static int id(Object t)throws Exception{return (Integer)field(t,"taskId");}
 private static int mode(Object t)throws Exception{return (Integer)t.getClass().getMethod("getWindowingMode").invoke(t);}
 private static boolean home(Object t)throws Exception{return (Integer)t.getClass().getMethod("getActivityType").invoke(t)==2;}
 private static boolean google(Object t)throws Exception{ComponentName c=(ComponentName)field(t,"baseActivity");return c!=null&&GOOGLE.equals(c.getPackageName());}
}