package local.origin.enhance;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import java.util.List;
import rikka.shizuku.Shizuku;

public class Main extends Activity implements ServiceConnection {
 UiKit uiKit;
 private int bg,card,ink,sub,accent,onAccent,tint,muted;
 private LinearLayout root;
 private TextView status,statusBadge,duration;
 private Button connect,gem;
 private Switch autoStart;
 private void askStarter(){
  new AlertDialog.Builder(this).setTitle("ユーザー補助の許可が必要です")
   .setMessage("Shizuku の「開始」を代わりに押すために使います。次の画面で「Origin Enhance：Shizuku 自動開始」をオンにしてください。\n\n「接続」を押したときだけ動き、Shizuku 以外の画面は読み取りません。Shizuku のペアリングは先に済ませておいてください。")
   .setNegativeButton("キャンセル",(d,w)->autoStart.setChecked(false)).setOnCancelListener(d->autoStart.setChecked(false))
   .setPositiveButton("設定を開く",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))).show();
 }
 private void connectPressed(){
  boolean alive=false;try{alive=Shizuku.pingBinder();}catch(Exception ignored){}
  if(alive||!autoStart.isChecked()){check(true);return;}
  if(!ShizukuStarter.enabled(this)){askStarter();return;}
  if(ShizukuStarter.run(this))status.setText("Shizuku を開始しています…");
  else Toast.makeText(this,"自動開始の準備ができていません。数秒待ってもう一度押すか、ユーザー補助をオンにし直してください",Toast.LENGTH_LONG).show();
 }
 private LinearLayout circleDetail,powerDetail;
 Switch toggle,powerToggle;
 private SeekBar powerTime;
 private int powerMs;
 private SeekBar slider;
 private volatile IBinder service;
 private boolean binding,updating;
 private int ms;
 boolean volumeActive;

 void configureVolume(int[] values){
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeIntArray(values);
   if(service==null||!service.transact(8,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();reply.readInt();reply.readInt();volumeActive=reply.readInt()!=0;
   want("volume",volumeActive);
   request(1);
  }catch(RemoteException e){throw new IllegalStateException("接続エラー");}
  finally{data.recycle();reply.recycle();}
 }

 private final Handler ui=new Handler(Looper.getMainLooper());
 private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName(Bar.PKG,Bar.class.getName())).daemon(true).processNameSuffix("homebar").version(89);
 private final Shizuku.OnBinderReceivedListener ready=()->runOnUiThread(()->check(false));
 private final Shizuku.OnBinderDeadListener dead=()->runOnUiThread(()->offline("Shizuku が停止しました"));
 private final Shizuku.OnRequestPermissionResultListener grant=(c,g)->runOnUiThread(()->{if(c==13&&g==0)check(false);});

 int dp(int n){return uiKit.dp(n);}
 int color(String day,String night){return Color.parseColor((getResources().getConfiguration().uiMode&48)==32?night:day);}
 GradientDrawable shape(int fill,int radius){return uiKit.round(fill,radius);}
 <T extends View>T add(LinearLayout group,T v,int h,int top){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.topMargin=dp(top);group.addView(v,p);return v;
 }
 LinearLayout panel(int fill){return uiKit.card(root,12);}
 TextView label(LinearLayout p,String s,int size,int color,int top){
  return uiKit.text(p,s,size,color,size>=18,top);
 }
 Button button(LinearLayout p,String s,boolean primary,View.OnClickListener action){
  return uiKit.button(p,s,primary,10,action);
 }

 protected void onCreate(Bundle b){
  super.onCreate(b);
  uiKit=new UiKit(this);
  bg=uiKit.bg;card=uiKit.card;ink=uiKit.ink;sub=uiKit.sub;accent=uiKit.accent;onAccent=uiKit.onAccent;tint=uiKit.tint;muted=uiKit.mutedBg;
  boolean dark=uiKit.dark;
  getWindow().setDecorFitsSystemWindows(false);
  getWindow().getDecorView(); WindowInsetsController ic=getWindow().getInsetsController();
  if(ic!=null)ic.setSystemBarsAppearance(dark?0:24,24);

  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);scroll.setClipToPadding(false);
  scroll.setOnApplyWindowInsetsListener((v,i)->{Insets r=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(r.left,r.top,r.right,r.bottom);return i;});
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(18),dp(16),dp(28));scroll.addView(root);

  // Header
  LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.HORIZONTAL);head.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout titleCol=new LinearLayout(this);titleCol.setOrientation(LinearLayout.VERTICAL);
  uiKit.text(titleCol,"Origin Enhance",28,ink,true,0);
  uiKit.text(titleCol,(OriginState.known()?"vivo X200 Pro • OriginOS 6 / 7 ユーティリティ":android.os.Build.MODEL+" • この機種は動作未確認"),13,sub,false,2);
  head.addView(titleCol,new LinearLayout.LayoutParams(0,-2,1f));
  TextView ver=uiKit.statusPill("0.6.1",4);
  head.addView(ver);
  root.addView(head,new LinearLayout.LayoutParams(-1,-2));

  // Shizuku status banner card
  LinearLayout shizCard=uiKit.card(root,14);
  LinearLayout shizRow=new LinearLayout(this);shizRow.setOrientation(LinearLayout.HORIZONTAL);shizRow.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout shizInfo=new LinearLayout(this);shizInfo.setOrientation(LinearLayout.VERTICAL);
  uiKit.text(shizInfo,"Shizuku サービス",15,ink,true,0);
  status=uiKit.text(shizInfo,"接続を確認しています…",12,sub,false,2);
  shizRow.addView(shizInfo,new LinearLayout.LayoutParams(0,-2,1f));
  statusBadge=uiKit.statusPill("確認中",0);
  shizRow.addView(statusBadge);
  shizCard.addView(shizRow,new LinearLayout.LayoutParams(-1,-2));
  connect=uiKit.button(shizCard,"Shizuku に接続",true,10,v->connectPressed());
  autoStart=uiKit.switchRow(shizCard,"Shizuku も自動で開始","「接続」を押すと Shizuku を開き、ワイヤレスデバッグの「開始」を代わりに押します",getPreferences(0).getBoolean("autoStart",false),(v,on)->{
   getPreferences(0).edit().putBoolean("autoStart",on).apply();
   if(on&&!ShizukuStarter.enabled(this))askStarter();
  });

  // Features (Notifications, Island, Tools)
  Features f=new Features(this,root,ink,sub,card);
  f.showPrimary();

  // Gestures & Search section
  uiKit.section(root,"ジェスチャーとショートカット",16);
  LinearLayout gCard=uiKit.card(root,0);

  // Circle to Search
  toggle=new Switch(this);toggle.setText("かこって検索（ホームバー長押し）");toggle.setTextSize(15);toggle.setTextColor(ink);
  toggle.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
  toggle.setThumbTintList(ColorStateList.valueOf(onAccent));
  toggle.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,sub}));
  add(gCard,toggle,44,0);
  uiKit.text(gCard,"縦画面でホームバー中央を長押し（指を動かすとキャンセル）",12,sub,false,0);
  circleDetail=new LinearLayout(this);circleDetail.setOrientation(LinearLayout.VERTICAL);
  ms=getPreferences(0).getInt("hold",520);
  duration=uiKit.text(circleDetail,"長押し判定時間　"+ms+" ms",13,ink,false,10);
  slider=new SeekBar(this);slider.setMax(85);slider.setProgress((ms-350)/10);slider.setContentDescription("長押し時間");
  slider.setProgressTintList(ColorStateList.valueOf(accent));slider.setThumbTintList(ColorStateList.valueOf(accent));
  add(circleDetail,slider,38,2);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){ms=350+n*10;duration.setText("長押し判定時間　"+ms+" ms");if(user){getPreferences(0).edit().putInt("hold",ms).apply();ui.removeCallbacks(update);ui.postDelayed(update,250);}}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
  uiKit.button(circleDetail,"かこって検索を試す",false,6,v->{if(!assistantReady())return;moveTaskToBack(true);startActivity(new Intent(this,Circle.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION));});
  gCard.addView(circleDetail,new LinearLayout.LayoutParams(-1,-2));
  toggle.setOnCheckedChangeListener((v,on)->{
   if(updating)return;
   setToggle(!on);
   if(on)new AlertDialog.Builder(this).setTitle("長押し検知をオンにしますか？").setMessage("Shizuku で全画面のタッチを読み取り、バー中央からの長押しを判定します。入力や座標は記録・送信しません。検索時は Google が画面情報を取得する場合があります。アプリを閉じても検知は続き、オフにすると停止します。再起動後も、Enhance が Shizuku に接続すると自動で再開します。").setNegativeButton("キャンセル",null).setPositiveButton("オンにする",(d,w)->request(2)).show();
   else request(3);
  });

  uiKit.divider(gCard);

  // Power Long Press -> Gemini
  powerToggle=new Switch(this);powerToggle.setText("電源長押しで Gemini を起動");powerToggle.setTextSize(15);powerToggle.setTextColor(ink);
  powerToggle.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
  powerToggle.setThumbTintList(ColorStateList.valueOf(onAccent));
  powerToggle.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,sub}));
  add(gCard,powerToggle,44,2);
  uiKit.text(gCard,"設定時間で小Vを停止し Gemini を起動。押し続けると純正電源メニューが開きます。",12,sub,false,0);
  powerDetail=new LinearLayout(this);powerDetail.setOrientation(LinearLayout.VERTICAL);
  powerMs=getPreferences(0).getInt("powerHold",530);
  TextView powerLabel=uiKit.text(powerDetail,"判定時間　"+powerMs+" ms",13,ink,false,10);
  powerTime=new SeekBar(this);powerTime.setMax(97);powerTime.setProgress((powerMs-530)/10);powerTime.setContentDescription("電源ボタンの判定時間");
  powerTime.setProgressTintList(ColorStateList.valueOf(accent));powerTime.setThumbTintList(ColorStateList.valueOf(accent));
  add(powerDetail,powerTime,38,2);
  powerTime.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){powerMs=530+10*n;powerLabel.setText("判定時間　"+powerMs+" ms");if(user){getPreferences(0).edit().putInt("powerHold",powerMs).apply();ui.removeCallbacks(powerUpdate);ui.postDelayed(powerUpdate,250);}}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
  gem=uiKit.button(powerDetail,"アシスタントを起動テスト",false,6,v->{if(!assistantReady())return;moveTaskToBack(true);request(4);});
  gCard.addView(powerDetail,new LinearLayout.LayoutParams(-1,-2));
  powerToggle.setOnCheckedChangeListener((v,on)->{if(updating)return;updating=true;powerToggle.setChecked(!on);updating=false;request(on?5:6);});

  f.showSecondary(gCard);

  uiKit.text(root,"端末の再起動後は Shizuku への接続が必要です。接続すると、前回オンだった検知を自動で再開します。",12,sub,false,16);
  setContentView(scroll);offline("未接続");
  if(!OriginState.known()&&!getPreferences(0).getBoolean("untested",false))Guide.untested(this);
  Shizuku.addRequestPermissionResultListener(grant);Shizuku.addBinderDeadListener(dead);Shizuku.addBinderReceivedListenerSticky(ready);
 }

 private final Runnable powerUpdate=()->{if(powerToggle.isChecked())request(5);};
 private final Runnable update=()->{if(toggle.isChecked())request(2);};
 void setToggle(boolean on){
  updating=true;toggle.setChecked(on);updating=false;
  if(circleDetail!=null)circleDetail.setVisibility(on?View.VISIBLE:View.GONE);
 }

 Runnable leave;
 @Override protected void onStop(){super.onStop();if(leave!=null)leave.run();}
 String frame(int from,int to)throws RemoteException{
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeInt(android.os.Process.myPid());data.writeInt(from);data.writeInt(to);
   if(b==null||!b.transact(13,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();return reply.readString();
  }finally{data.recycle();reply.recycle();}
 }

 void frames(String text)throws RemoteException{
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeString(text);
   if(b==null||!b.transact(14,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();
  }finally{data.recycle();reply.recycle();}
 }

 String player(int mode)throws RemoteException{
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeInt(mode);
   if(b==null||!b.transact(9,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();return reply.readString();
  }finally{data.recycle();reply.recycle();}
 }

 String optimize(Packages.Item x,long installed,int i,int mode,int[] values,SharedPreferences prefs,String key)throws RemoteException{
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeString(x.id);data.writeString(x.label);
   data.writeInt(x.app.uid);data.writeLong(installed);data.writeInt(i);data.writeInt(mode);
   data.writeInt(prefs.getInt(key,-1));
   data.writeStrongBinder(new Binder(){
    protected boolean onTransact(int code,Parcel in,Parcel out,int flags){
     if(code!=1||Binder.getCallingUid()!=2000)throw new SecurityException();
     int v=in.readInt();
     if(v!=-1&&!Optimize.valid(i,v))throw new IllegalArgumentException();
     SharedPreferences.Editor e=prefs.edit();
     boolean ok=(v==-1?e.remove(key):e.putInt(key,v)).commit();
     out.writeNoException();out.writeInt(ok?1:0);return true;
    }
   });
   if(b==null||!b.transact(11,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();values[i]=reply.readInt();return reply.readString();
  }finally{data.recycle();reply.recycle();}
 }

 void optimizeBatch(List<Packages.Item> targets,long[] installs,boolean[] mask,int mode,
                    SharedPreferences prefs,String[][] keys,int[][] values,String[][] results)throws RemoteException{
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   int maskBits=0;
   for(int j=0;j<4;j++)if(mask[j])maskBits|=1<<j;
   data.writeInterfaceToken(Bar.PKG);
   data.writeInt(mode);
   data.writeInt(maskBits);
   data.writeStrongBinder(new Binder(){
    protected boolean onTransact(int code,Parcel in,Parcel out,int flags){
     if(code!=2||Binder.getCallingUid()!=2000)throw new SecurityException();
     int appIdx=in.readInt(),itemIdx=in.readInt(),v=in.readInt();
     if(appIdx<0||appIdx>=keys.length||itemIdx<0||itemIdx>=4)throw new IllegalArgumentException();
     if(v!=-1&&!Optimize.valid(itemIdx,v))throw new IllegalArgumentException();
     SharedPreferences.Editor e=prefs.edit();
     String k=keys[appIdx][itemIdx];
     boolean ok=(v==-1?e.remove(k):e.putInt(k,v)).commit();
     out.writeNoException();out.writeInt(ok?1:0);return true;
    }
   });
   data.writeInt(targets.size());
   for(int a=0;a<targets.size();a++){
    Packages.Item x=targets.get(a);
    data.writeString(x.id);data.writeString(x.label);data.writeInt(x.app.uid);data.writeLong(installs[a]);
    for(int j=0;j<4;j++)data.writeInt(prefs.getInt(keys[a][j],-1));
   }
   if(b==null||!b.transact(12,data,reply,0))throw new IllegalStateException("Shizuku 未接続");
   reply.readException();
   int count=reply.readInt();
   for(int a=0;a<count&&a<targets.size();a++){
    for(int j=0;j<4;j++)values[a][j]=reply.readInt();
    for(int j=0;j<4;j++)results[a][j]=reply.readString();
   }
  }finally{data.recycle();reply.recycle();}
 }

 boolean connected(){return service!=null&&service.isBinderAlive();}
 Backup backup;
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if((code==711||code==712)&&result==RESULT_OK&&data!=null&&data.getData()!=null&&backup!=null)backup.result(code,data.getData());
 }
 String assistant(int mode){
  IBinder b=service;Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeInt(mode);
   if(b!=null&&b.transact(10,data,reply,0)){reply.readException();return reply.readString();}
  }catch(Exception ignored){}finally{data.recycle();reply.recycle();}
  return "unknown";
 }
 private boolean assistantAsked;
 /** True when the assistant can be called; otherwise explains and offers the repair. */
 private boolean assistantReady(){
  String state=assistant(0);
  if(state.equals("ok")||state.equals("unknown"))return true;
  assistantAsked=true;
  AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("アシスタントが未設定です").setNegativeButton("閉じる",null);
  if(state.equals("blank"))d.setMessage("既定のアシスタントは Google ですが、OS の音声アシスタント設定（voice_interaction_service）が空のため、かこって検索と Gemini が起動しません。\n\nこの設定に Google を登録します。ほかの設定は変更しません。")
   .setPositiveButton("修復する",(x,w)->{
    getSharedPreferences("secure_restore",0).edit().putString("voice_interaction_service","").apply();
    Toast.makeText(this,assistant(1).equals("ok")?"修復しました。もう一度お試しください":"修復できませんでした",Toast.LENGTH_LONG).show();
   });
  else d.setMessage("既定のアシスタントが Google ではありません。端末の設定で既定のデジタルアシスタントを Google にしてください。");
  d.show();return false;
 }
 String[] originStates(){
  IBinder b=service;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);
   if(b!=null&&b.transact(7,data,reply,0)){
    reply.readException();
    return new String[]{reply.readString(),reply.readString()};
   }
  }catch(Exception ignored){}finally{data.recycle();reply.recycle();}
  return new String[]{"",""};
 }

 void offline(String msg){
  service=null;volumeActive=false;binding=false;setToggle(false);toggle.setEnabled(false);
  updating=true;powerToggle.setChecked(false);powerToggle.setEnabled(false);updating=false;
  if(powerDetail!=null)powerDetail.setVisibility(View.GONE);
  gem.setEnabled(false);gem.setAlpha(.5f);
  status.setText(msg);
  if(statusBadge!=null){statusBadge.setText("未接続");statusBadge.setTextColor(uiKit.errFg);statusBadge.setBackground(uiKit.round(uiKit.errBg,99));}
  connect.setVisibility(View.VISIBLE);
 }
 void check(boolean prompt){
  if(isDestroyed()||binding)return;
  try{
   if(!Shizuku.pingBinder()){offline("Shizuku を起動して接続してください");return;}
   if(Shizuku.checkSelfPermission()!=0){offline("利用には Shizuku の許可が必要です");if(prompt)Shizuku.requestPermission(13);return;}
   if(service!=null&&service.isBinderAlive()){request(1);return;}
   binding=true;status.setText("接続中…");Shizuku.bindUserService(args,this);
   ui.postDelayed(()->{if(binding)offline("接続がタイムアウトしました");},6000);
  }catch(Exception e){offline("接続できませんでした");}
 }
 public void onServiceConnected(ComponentName n,IBinder s){binding=false;service=s;request(1);resume();
  // Harmless when the swipe is not assigned to Origin Player; the helper checks first.
  new Thread(()->{try{player(3);}catch(Exception ignored){}try{frames(Frame.saved(this));}catch(Exception e){android.util.Log.w("OEFrame","resume",e);}},"PlayerLink").start();
 }
 private void want(String name,boolean on){getPreferences(0).edit().putBoolean("want_"+name,on).apply();}
 /** A restarted helper forgets everything; turn back on only what the user last left on. */
 private void resume(){
  android.content.SharedPreferences p=getPreferences(0),v=getSharedPreferences("features",0);
  if(service!=null&&p.getBoolean("want_circle",false)&&!toggle.isChecked())request(2);
  if(service!=null&&p.getBoolean("want_power",false)&&!powerToggle.isChecked())request(5);
  if(service!=null&&p.getBoolean("want_volume",false)&&!volumeActive){
   int[] values=new int[5];for(int i=0;i<5;i++)values[i]=v.getInt("volume"+i,0);
   try{configureVolume(values);}catch(RuntimeException e){Toast.makeText(this,"音量の検知を再開できませんでした",Toast.LENGTH_LONG).show();}
  }
 }
 private int retries;
 public void onServiceDisconnected(ComponentName n){
  offline("検知は停止しています");
  // A closing older screen can stop the shared helper; reconnect, but never loop on a crashing one.
  if(retries++<3)ui.postDelayed(()->{if(!isFinishing()&&!isDestroyed())check(false);},800);
 }
 void request(int cmd){
  if(service==null)return;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeInt(cmd==5?powerMs:ms);
   if(!service.transact(cmd,data,reply,0))throw new RemoteException();
   reply.readException();int value=reply.readInt();int power=reply.readInt();volumeActive=reply.readInt()!=0;
   if(cmd==2||cmd==3)want("circle",value>0);
   if(cmd==5||cmd==6)want("power",power>0);
   if(power>0)powerTime.setProgress((power-530)/10);
   updating=true;powerToggle.setChecked(power>0);powerToggle.setEnabled(true);updating=false;
   if(powerDetail!=null)powerDetail.setVisibility(power>0?View.VISIBLE:View.GONE);
   if(value>0)slider.setProgress((value-350)/10);
   setToggle(value>0);toggle.setEnabled(true);gem.setEnabled(true);gem.setAlpha(1f);connect.setVisibility(View.GONE);
   boolean any=value>0||power>0||volumeActive;
   if((value>0||power>0)&&(cmd==1||cmd==2||cmd==5)&&!assistantAsked)assistantReady();
   status.setText(any?"バックグラウンド入力検知が動作中":"接続済み（検知スイッチはオフ）");
   if(statusBadge!=null){
    statusBadge.setText(any?"動作中":"接続済");
    statusBadge.setTextColor(uiKit.okFg);
    statusBadge.setBackground(uiKit.round(uiKit.okBg,99));
   }
  }catch(IllegalStateException e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}
   catch(Exception e){offline("接続を再確認してください");}
  finally{data.recycle();reply.recycle();}
 }
 protected void onResume(){super.onResume();retries=0;check(false);if(Flavor.ISLAND)IslandListener.reconnect(this);}
 protected void onDestroy(){
  ui.removeCallbacksAndMessages(null);
  Shizuku.removeBinderReceivedListener(ready);Shizuku.removeBinderDeadListener(dead);Shizuku.removeRequestPermissionResultListener(grant);
  try{if(service!=null||binding)Shizuku.unbindUserService(args,this,!toggle.isChecked()&&!powerToggle.isChecked()&&!volumeActive);}catch(Exception ignored){}
  super.onDestroy();
 }
}
