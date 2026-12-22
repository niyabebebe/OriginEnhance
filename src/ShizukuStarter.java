package local.origin.enhance;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.os.*;
import android.view.accessibility.*;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

/** Presses Shizuku's own wireless "start" button once, only after the user taps connect in Enhance. */
public class ShizukuStarter extends AccessibilityService {
 static final String TARGET="moe.shizuku.privileged.api";
 private static volatile ShizukuStarter live;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private long until;
 private boolean clicked;

 static boolean ready(){return live!=null;}
 static boolean enabled(Context c){
  String all=android.provider.Settings.Secure.getString(c.getContentResolver(),"enabled_accessibility_services");
  if(all!=null)for(String s:all.split(":")){
   ComponentName n=ComponentName.unflattenFromString(s);
   if(n!=null&&n.getPackageName().equals(c.getPackageName())&&n.getClassName().equals(ShizukuStarter.class.getName()))return true;
  }
  return false;
 }
 /** Opens Shizuku and starts it. False when the service or Shizuku is unavailable. */
 static boolean run(Context from){
  ShizukuStarter s=live;
  Intent open=from.getPackageManager().getLaunchIntentForPackage(TARGET);
  if(s==null||open==null)return false;
  s.ui.removeCallbacksAndMessages(null);
  s.clicked=false;s.until=SystemClock.uptimeMillis()+40000;
  from.startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));
  s.ui.postDelayed(s.tick,700);
  return true;
 }
 private final Runnable tick=this::step;
 private void step(){
  if(until==0)return;
  if(running()){
   until=0;
   // Let Shizuku finish its own start screen before coming back.
   ui.postDelayed(()->startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP)),800);
   return;
  }
  if(SystemClock.uptimeMillis()>until){
   until=0;
   Toast.makeText(this,clicked?"Shizuku を開始できませんでした。Wi-Fi とペアリングを確認してください":"「開始」ボタンが見つかりませんでした。手動で開始してください",Toast.LENGTH_LONG).show();
   return;
  }
  if(!clicked)try{clicked=press();}catch(RuntimeException ignored){}
  ui.postDelayed(tick,600);
 }
 private static boolean running(){try{return Shizuku.pingBinder();}catch(RuntimeException e){return false;}}
 private boolean press(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null||!TARGET.contentEquals(String.valueOf(root.getPackageName())))return false;
  AccessibilityNodeInfo title=title(root,0);
  // The start button of the same card: the nearest ancestor of the title that holds one.
  for(AccessibilityNodeInfo n=title;n!=null;n=n.getParent()){
   java.util.List<AccessibilityNodeInfo> found=n.findAccessibilityNodeInfosByViewId("android:id/button1");
   if(found.size()>1)break;
   if(found.size()==1)return found.get(0).isEnabled()&&found.get(0).performAction(AccessibilityNodeInfo.ACTION_CLICK);
  }
  scroll(root,0);
  return false;
 }
 private static AccessibilityNodeInfo title(AccessibilityNodeInfo n,int depth){
  if(n==null||depth>30)return null;
  String t=n.getText()==null?"":n.getText().toString().toLowerCase(java.util.Locale.ROOT);
  if(t.length()<60&&(t.contains("ワイヤレスデバッグ")||t.contains("wireless debugging")||t.contains("无线调试")))return n;
  for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo r=title(n.getChild(i),depth+1);if(r!=null)return r;}
  return null;
 }
 private static boolean scroll(AccessibilityNodeInfo n,int depth){
  if(n==null||depth>30)return false;
  if(n.isScrollable())return n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
  for(int i=0;i<n.getChildCount();i++)if(scroll(n.getChild(i),depth+1))return true;
  return false;
 }
 protected void onServiceConnected(){live=this;}
 public void onAccessibilityEvent(AccessibilityEvent e){}
 public void onInterrupt(){}
 public boolean onUnbind(Intent i){stop();return super.onUnbind(i);}
 public void onDestroy(){stop();super.onDestroy();}
 private void stop(){if(live==this)live=null;until=0;ui.removeCallbacksAndMessages(null);}
}