package local.origin.enhance;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Icon;
import android.media.session.*;
import android.os.*;
import android.service.notification.*;
import java.util.*;

/** Forwards notifications to the OriginOS island (generic, navigation and call cards). */
public final class IslandListener extends NotificationListenerService {
 static final String PREFS="island";
 private final Map<String,int[]> live=new HashMap<>(); // key -> {id, kind}
 private final Map<String,String> lastText=new HashMap<>();

 static boolean enabled(Context c){return c.getSharedPreferences(PREFS,0).getBoolean("enabled",false);}

 private BroadcastReceiver state;

 static volatile boolean connected;

 /** After an app update the system may leave us unbound; re-enabling the component makes it bind again. */
 static void reconnect(Context c){
  if(!enabled(c)||connected)return;
  Context a=c.getApplicationContext();
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   if(connected)return;
   ComponentName n=new ComponentName(a,IslandListener.class);
   PackageManager pm=a.getPackageManager();
   pm.setComponentEnabledSetting(n,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
   pm.setComponentEnabledSetting(n,PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
  },3000);
 }

 @Override public void onListenerDisconnected(){connected=false;}

 private final Handler main=new Handler(Looper.getMainLooper());

 @Override public void onListenerConnected(){
  connected=true;
  getSystemService(NotificationManager.class).deleteNotificationChannel("island_keep"); // left by dev1
  if(state!=null)return;
  state=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent r){
   boolean ok=r.getBooleanExtra("SUPERX_STATE",false);
   c.getSharedPreferences(PREFS,0).edit().putString("result",ok?"表示OK":"拒否").apply();
   if(ok)return;
   // A rejected card loses its tag and stays behind as an ordinary duplicate; drop it.
   NotificationManager nm=c.getSystemService(NotificationManager.class);
   for(StatusBarNotification s:nm.getActiveNotifications())if(s.getTag()==null)nm.cancel(s.getId());
  }};
  registerReceiver(state,new IntentFilter("android.app.action.SUPERX_STATE"),Context.RECEIVER_NOT_EXPORTED);
  lock=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent r){
   if(Intent.ACTION_SCREEN_OFF.equals(r.getAction())){for(Integer id:new ArrayList<>(codes))endCode(id);return;}
   Runnable p=pending;pending=null;
   if(p!=null&&SystemClock.elapsedRealtime()-pendingAt<CodeCopy.HOLD_MS)p.run();
  }};
  IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);
  registerReceiver(lock,f);
 }

 // One-time codes: never on the lock screen; one that arrives there is shown right after unlocking.
 private BroadcastReceiver lock;
 private Runnable pending;
 private long pendingAt;
 private final Set<Integer> codes=new HashSet<>();
 private void endCode(int id){if(codes.remove(id))Island.end(this,id,Island.SCENE_GENERIC);}
 private void postCode(String key,String pkg,String app,String code){
  int id=cardId(key);
  Runnable show=()->{
   Island.post(this,id,CodeCopy.card(this,id,code,app,Island.appIcon(this,pkg)));
   codes.add(id);
   int turn=posts.merge(id,1,Integer::sum);
   main.postDelayed(()->{if(posts.getOrDefault(id,0)==turn)endCode(id);},CodeCopy.HOLD_MS);
  };
  if(getSystemService(KeyguardManager.class).isKeyguardLocked()){pending=show;pendingAt=SystemClock.elapsedRealtime();log(this,app,"確認コード（ロック解除後に表示）");}
  else{show.run();log(this,app,"転送（確認コード）");}
 }

 @Override public void onDestroy(){
  if(lock!=null)try{unregisterReceiver(lock);}catch(Throwable ignored){}
  if(state!=null)try{unregisterReceiver(state);}catch(Throwable ignored){}
  connected=false;
  super.onDestroy();
 }

 @Override public void onNotificationPosted(StatusBarNotification sbn){
  try{handle(sbn);}catch(Throwable e){
   log(this,sbn.getPackageName(),"エラー "+e.getClass().getSimpleName());
  }
 }

 /** Records what happened to a notification. Never stores its text. */
 static void log(Context c,String app,String what){
  SharedPreferences sp=c.getSharedPreferences(PREFS,0);
  String line=new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date())+"  "+app+"："+what;
  String[] old=sp.getString("log","").split("\n");
  StringBuilder b=new StringBuilder(line);
  for(int i=0;i<old.length&&i<39;i++)if(!old[i].isEmpty())b.append('\n').append(old[i]);
  sp.edit().putString("log",b.toString()).apply();
 }

 private void handle(StatusBarNotification sbn)throws Exception{
  SharedPreferences sp=getSharedPreferences(PREFS,0);
  if(!sp.getBoolean("enabled",false))return;
  String pkg=sbn.getPackageName();
  if(pkg.equals(getPackageName())||pkg.equals("android")||pkg.equals("com.android.systemui"))return;
  Notification n=sbn.getNotification();
  if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return;
  Bundle ex=n.extras;
  MediaSession.Token token=ex.getParcelable(Notification.EXTRA_MEDIA_SESSION);
  boolean call=Notification.CATEGORY_CALL.equals(n.category)&&activeCall(sbn);
  boolean nav=Notification.CATEGORY_NAVIGATION.equals(n.category);
  boolean media=!call&&!nav&&(token!=null||Notification.CATEGORY_TRANSPORT.equals(n.category));
  boolean ongoing=(n.flags&Notification.FLAG_ONGOING_EVENT)!=0;
  if(!call&&!nav&&ongoing)return; // plain ongoing notifications (downloads, services) would pin the island
  if(Notification.CATEGORY_CALL.equals(n.category)&&!call){ // the call is over
   int[] old=live.get(sbn.getKey());
   if(old!=null)finish(sbn.getKey());
   return; // apps repost ended calls, old ones too; they stay in the shade only
  }
  CharSequence t=ex.getCharSequence(Notification.EXTRA_TITLE),x=ex.getCharSequence(Notification.EXTRA_TEXT);
  String title=t==null?"":t.toString(),text=x==null?"":x.toString();
  if(title.isEmpty()&&text.isEmpty())return;
  String key=sbn.getKey();
  if(media)return; // OriginGhostPlayer shows music with the native animation
  String sig=title+"\n"+text;
  if(sig.equals(lastText.get(key)))return;
  lastText.put(key,sig);
  String app=pkg;
  try{app=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception ignored){}
  Set<String> seen=sp.getStringSet("seenPkgs",Collections.emptySet());
  if(!seen.contains(pkg)){seen=new HashSet<>(seen);seen.add(pkg);sp.edit().putStringSet("seenPkgs",seen).apply();}
  if(sp.getStringSet("denied",Collections.emptySet()).contains(pkg)){log(this,app,"スキップ（アプリを拒否中）");return;}
  if(!call&&!nav&&sp.getBoolean("code",false)){
   CharSequence big=ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
   CharSequence[] lines=ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
   String code=CodeFinder.find(title,text,big,lines==null||lines.length==0?null:lines[lines.length-1]);
   if(code!=null){postCode(key,pkg,app,code);return;}
  }
  String type=nav?"nav":call?"call":"generic";
  if(!sp.getBoolean(type,true)){log(this,app,"スキップ（種類がオフ："+type+"）");return;}

  Island.Card c=new Island.Card();
  c.kind=call?Island.CALL:nav?Island.NAV:Island.GENERIC;
  c.title=title;c.text=text;c.app=app;
  if(n.getLargeIcon()!=null)c.icon=Island.raster(this,pkg,n.getLargeIcon(),192,0);
  if(c.icon==null)c.icon=Island.appIcon(this,pkg);
  int id=cardId(key);
  c.click=n.contentIntent;
  if(c.click==null){
   Intent li=getPackageManager().getLaunchIntentForPackage(pkg);
   if(li==null)li=new Intent(this,Main.class);
   c.click=PendingIntent.getActivity(this,id,li,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  }
  if(call)callButtons(c,n,pkg);
  Island.post(this,id,c);
  int turn=posts.merge(id,1,Integer::sum);
  if(c.kind!=Island.GENERIC)live.put(key,new int[]{id,c.kind});
  else{
   live.remove(key);
   main.postDelayed(()->{if(posts.getOrDefault(id,0)==turn)Island.end(this,id,Island.SCENE_GENERIC);},8000); // unless updated since
  }
  log(this,app,"転送（"+type+"）");
 }

 private final Map<Integer,Integer> posts=new HashMap<>(); // card id -> number of posts

 /** Apps also use the call category for missed calls; those must not stay on the island. */
 private boolean activeCall(StatusBarNotification sbn){
  Notification n=sbn.getNotification();Bundle x=n.extras;
  if((n.flags&(Notification.FLAG_ONGOING_EVENT|Notification.FLAG_INSISTENT))!=0||n.fullScreenIntent!=null)return true;
  // Discord keeps the answer action on its silent "call ended" notification, so the actions alone prove nothing.
  Ranking r=new Ranking();
  boolean quiet=getCurrentRanking().getRanking(sbn.getKey(),r)&&r.getImportance()<NotificationManager.IMPORTANCE_DEFAULT;
  if(quiet)return false;
  return x.getParcelable(Notification.EXTRA_ANSWER_INTENT)!=null||x.getParcelable(Notification.EXTRA_HANG_UP_INTENT)!=null||n.actions!=null&&n.actions.length>1;
 }

 static int cardId(String key){return 0x4000|(key.hashCode()&0x3fff);}

 private void callButtons(Island.Card c,Notification n,String pkg){
  if(n.actions==null)return;
  PendingIntent yes=n.extras.getParcelable(Notification.EXTRA_ANSWER_INTENT);
  PendingIntent no=n.extras.getParcelable(Notification.EXTRA_DECLINE_INTENT),off=n.extras.getParcelable(Notification.EXTRA_HANG_UP_INTENT);
  for(Notification.Action a:n.actions){
   if(a==null||a.actionIntent==null||c.buttons.size()==3)continue;
   int color=a.actionIntent.equals(yes)?0xFF2FA84F:a.actionIntent.equals(no)||a.actionIntent.equals(off)?0xFFE5483D:0xFF3A3A3C;
   Icon i=a.getIcon()==null?null:Island.raster(this,pkg,a.getIcon(),96,0xFFFFFFFF);
   c.buttons.add(new Island.Btn(a.title==null?" ":a.title.toString(),i,a.actionIntent,color));
  }
 }

 private void finish(String key){
  lastText.remove(key);
  int[] v=live.remove(key);
  if(v!=null)Island.end(this,v[0],v[1]==Island.CALL?Island.SCENE_CALL:Island.SCENE_GENERIC);
 }

 @Override public void onNotificationRemoved(StatusBarNotification sbn){finish(sbn.getKey());}
}