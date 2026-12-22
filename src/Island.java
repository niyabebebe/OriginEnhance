package local.origin.enhance;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import java.lang.reflect.Method;
import java.util.*;

/** Posts vivo SuperX (OriginOS island) cards. Own implementation of the notification-extras protocol. */
final class Island {
 static final String TAG="VIVO_SUPERX_TAG",CHANNEL="island";
 static final String SCENE_GENERIC="NAVIGATION",SCENE_CALL="NAVIGATION";
 static final String[] SCENES={"NAVIGATION","MOVIE","HEALTH_REGISTER","TAXI","TAKEOUT","DELIEVERY","CAR_STATE","METTING","TRAIN","FLIGHT","INCALLING","VOIPCALL","TIMER","RIDE_GUIDE","CRITICAL"};
 static final String P="notification.superx.";

 /** Result of the last scene grant, shown in the settings dialog. */
 static String grantState="未実行";

 static void grantScenes(Context c){
  try{
   NotificationManager nm=c.getSystemService(NotificationManager.class);
   Method m=NotificationManager.class.getMethod("setSuperXInfosSceneList",List.class,List.class,List.class,List.class);
   ArrayList<String> scenes=new ArrayList<>(Arrays.asList(SCENES)),on=new ArrayList<>(),pk=new ArrayList<>(),ok=new ArrayList<>();
   for(int i=0;i<scenes.size();i++){on.add("true");pk.add(c.getPackageName());ok.add("true");}
   m.invoke(nm,scenes,on,pk,ok);
   String st="";
   try{
    Method g=NotificationManager.class.getMethod("getSceneStatus",String.class,String.class);
    st=" status="+g.invoke(nm,c.getPackageName(),"NAVIGATION");
   }catch(Throwable e){st=" status=?"+e.getClass().getSimpleName();}
   grantState="許可済み"+st;
  }catch(Throwable e){
   Throwable t=e.getCause()!=null?e.getCause():e;
   grantState="失敗："+t.getClass().getSimpleName()+(t.getMessage()!=null?" "+t.getMessage():"");
  }
 }

 static void channel(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(nm.getNotificationChannel(CHANNEL)!=null)return;
  NotificationChannel ch=new NotificationChannel(CHANNEL,"島の通知",NotificationManager.IMPORTANCE_HIGH);
  ch.setShowBadge(false);ch.setSound(null,null);ch.enableVibration(false);
  nm.createNotificationChannel(ch);
 }

 static Icon small(Context c){
  int id=c.getResources().getIdentifier("icon","drawable",c.getPackageName());
  return id!=0?Icon.createWithResource(c,id):blank();
 }
 static Icon blank(){return Icon.createWithBitmap(Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888));}

 static Icon appIcon(Context c,String pkg){
  try{
   Drawable d=c.getPackageManager().getApplicationIcon(pkg);
   Bitmap b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
   Canvas cv=new Canvas(b);d.setBounds(0,0,96,96);d.draw(cv);
   return Icon.createWithBitmap(b);
  }catch(Throwable e){return blank();}
 }

 static final int GENERIC=0,CALL=1,NAV=2;

 static final class Btn{
  final String label;final Icon icon;final PendingIntent run;final int color;
  Btn(String label,Icon icon,PendingIntent run,int color){this.label=label;this.icon=icon;this.run=run;this.color=color;}
 }

 static final class Card{
  int kind;String title,text,app,pill;Icon icon;PendingIntent click;
  final List<Btn> buttons=new ArrayList<>();
  String scene(){return kind==CALL?SCENE_CALL:SCENE_GENERIC;}
 }

 /** Renders any icon into a bitmap, resolving resource icons against the app that owns them. */
 static Icon raster(Context c,String pkg,Icon src,int size,int tint){
  try{
   Drawable d=src.loadDrawable(c.createPackageContext(pkg,0));
   if(d==null)return null;
   d=d.mutate();if(tint!=0)d.setTint(tint);
   Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
   d.setBounds(0,0,size,size);d.draw(new Canvas(b));
   return Icon.createWithBitmap(b);
  }catch(Throwable e){return null;}
 }

 static Bundle bundle(Card k){
  // The system rejects cards whose title or content is blank, or whose clickResp is missing.
  String alt=k.app==null||k.app.trim().isEmpty()?"通知":k.app;
  String title=k.title==null||k.title.trim().isEmpty()?alt:k.title;
  String text=k.text==null||k.text.trim().isEmpty()?alt:k.text;
  Icon icon=k.icon!=null?k.icon:blank();
  int n=Math.min(3,k.buttons.size());
  int template=k.kind==NAV?9:n>0?8:4;
  Bundle b=new Bundle();
  b.putInt(P+"operation",0);
  b.putBoolean(P+"showNotify",true);
  b.putInt(P+"template",template);
  b.putString(P+"scene",k.scene());
  // Must grow with every update, also across restarts: lower values are rejected, equal ones may not be redrawn.
  b.putInt(P+"changedRecord",(int)((System.currentTimeMillis()-1700000000000L)/100));
  b.putBoolean(P+"sound",false);
  b.putBoolean(P+"dismissWhenKill",true);
  b.putBoolean(P+"disableInvertColor",true);
  b.putInt(P+"displays",65792);
  b.putParcelable(P+"clickResp",k.click);
  Bundle base=new Bundle();
  base.putParcelable(P+"baseInfos.icon",icon);
  base.putCharSequence(P+"baseInfos.title",title);
  base.putCharSequence(P+"baseInfos.content",text);
  base.putInt(P+"baseInfos.subInfo",1);
  base.putString(P+"baseInfos.subText",alt);
  b.putBundle(P+"baseInfos",base);
  Bundle infos=new Bundle();
  infos.putString(P+"infos.describe",title);
  infos.putString(P+"infos.coreInfo",text);
  infos.putParcelable(P+"infos.image",icon);
  infos.putParcelable(P+"infos.imageClickResp",k.click);
  if(template==9){
   infos.putString(P+"infos.mainHighlightText",title);
   infos.putString(P+"infos.mainNormalText",text);
   infos.putParcelable(P+"infos.dirIcon",icon);
   infos.putCharSequence(P+"infos.dirSubText",alt);
  }else if(template==8){
   ArrayList<String> tx=new ArrayList<>();ArrayList<Icon> ic=new ArrayList<>();ArrayList<PendingIntent> cl=new ArrayList<>();
   ArrayList<Integer> fg=new ArrayList<>(),bg=new ArrayList<>();
   for(Btn x:k.buttons.subList(0,n)){tx.add(x.label);ic.add(x.icon!=null?x.icon:blank());cl.add(x.run);fg.add(Color.WHITE);bg.add(x.color);}
   infos.putInt(P+"infos.btnType",1);
   infos.putStringArrayList(P+"infos.btnTextList",tx);
   infos.putParcelableArrayList(P+"infos.btnIconList",ic);
   infos.putParcelableArrayList(P+"infos.btnClickRespList",cl);
   infos.putIntegerArrayList(P+"infos.btnTextColorList",fg);
   infos.putIntegerArrayList(P+"infos.btnColorList",bg);
  }
  b.putBundle(P+"infos",infos);
  Bundle sh=new Bundle();
  sh.putParcelable(P+"shortInfos.image",icon);
  sh.putString(P+"shortInfos.coreInfoShort",text);
  sh.putString(P+"shortInfos.describeShort",title);
  sh.putParcelable(P+"shortInfos.imageClickResp",k.click);
  b.putBundle(P+"shortInfos",sh);
  Bundle isl=new Bundle();
  isl.putInt("island.superx.leftTemplate",1);
  isl.putInt("island.superx.rightTemplate",6);
  isl.putBoolean("island.superx.showBarWhenCard",false);
  isl.putInt("island.superx.islandClick",0);
  Bundle left=new Bundle();
  left.putParcelable("island.superx.leftInfo.icon",icon);
  left.putString("island.superx.leftInfo.content",k.pill!=null?"":title);
  isl.putBundle("island.superx.leftInfo",left);
  Bundle right=new Bundle();
  right.putCharSequence("island.superx.rightInfo.capsuleContent",k.pill!=null?k.pill:k.kind==NAV?text:alt);
  isl.putBundle("island.superx.rightInfo",right);
  b.putBundle(P+"island",isl);
  Bundle cap=new Bundle();
  cap.putInt(P+"capsule.state",1);
  cap.putParcelable(P+"capsule.icon",icon);
  cap.putString(P+"capsule.content",k.pill!=null?k.pill:alt);
  b.putBundle(P+"capsule",cap);
  return b;
 }

 static void post(Context c,int id,Card k){post(c,id,k.scene(),bundle(k),k.title,k.text,true);}
 static void post(Context c,int id,String scene,Bundle extras,String title,String text,boolean ongoing){
  grantScenes(c);channel(c);
  Notification.Builder nb=new Notification.Builder(c,CHANNEL)
   .setContentTitle(title).setContentText(text).setSmallIcon(small(c))
   .setOnlyAlertOnce(true).setOngoing(true).setAutoCancel(true).addExtras(extras);
  c.getSystemService(NotificationManager.class).notify(TAG,id,nb.build());
 }

 static void end(Context c,int id,String scene){
  try{
   Bundle b=new Bundle();
   b.putInt(P+"operation",2);b.putInt(P+"template",4);b.putBoolean(P+"showNotify",false);b.putString(P+"scene",scene);b.putInt(P+"changedRecord",Integer.MAX_VALUE);
   channel(c);
   Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(blank()).setContentTitle("").setContentText("").setOnlyAlertOnce(true).addExtras(b).build();
   NotificationManager nm=c.getSystemService(NotificationManager.class);
   nm.notify(TAG,id,n);
   new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{nm.cancel(TAG,id);nm.cancel(id);},400);
  }catch(Throwable ignored){}
 }
}
