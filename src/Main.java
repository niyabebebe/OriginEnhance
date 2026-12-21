package local.origin.enhance;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import rikka.shizuku.Shizuku;
public class Main extends Activity implements ServiceConnection {
 private int bg,card,ink,sub,accent,onAccent,tint,muted;
 private LinearLayout root;
 private TextView status,duration;
 private Button connect,gem;
 private Switch toggle,powerToggle;
 private SeekBar powerTime;
 private int powerMs;
 private SeekBar slider;
 private IBinder service;
 private boolean binding,updating;
 private int ms;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName(Bar.PKG,Bar.class.getName())).daemon(true).processNameSuffix("homebar").version(16);
 private final Shizuku.OnBinderReceivedListener ready=()->runOnUiThread(()->check(false));
 private final Shizuku.OnBinderDeadListener dead=()->runOnUiThread(()->offline("Shizuku が停止しました"));
 private final Shizuku.OnRequestPermissionResultListener grant=(c,g)->runOnUiThread(()->{if(c==13&&g==0)check(false);});
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int color(String day,String night){return Color.parseColor((getResources().getConfiguration().uiMode&48)==32?night:day);}
 GradientDrawable shape(int fill,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));return d;}
 <T extends View>T add(LinearLayout group,T v,int h,int top){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.topMargin=dp(top);group.addView(v,p);return v;
 }
 LinearLayout panel(int fill){
  LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(20),dp(18),dp(20),dp(20));p.setBackground(shape(fill,26));return add(root,p,-2,14);
 }
 TextView label(LinearLayout p,String s,int size,int color,int top){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setLineSpacing(dp(2),1);v.setIncludeFontPadding(false);
  if(size>=18)v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return add(p,v,-2,top);
 }
 Button button(LinearLayout p,String s,boolean primary,View.OnClickListener action){
  Button v=new Button(this);v.setAllCaps(false);v.setText(s);v.setTextSize(15);v.setTextColor(primary?onAccent:accent);v.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22808080),shape(primary?accent:tint,28),null));v.setOnClickListener(action);return add(p,v,48,14);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  bg=color("#F7F9FF","#10141B");card=color("#E9EFF9","#1D222C");ink=color("#171C24","#E1E7F1");sub=color("#444C59","#C3CAD8");
  accent=color("#285CA6","#ABC9FF");onAccent=color("#FFFFFF","#002F66");tint=color("#D7E6FF","#183E70");muted=color("#DCE4F0","#303846");
  boolean dark=(getResources().getConfiguration().uiMode&48)==32;
  getWindow().setDecorFitsSystemWindows(false);
  getWindow().getDecorView(); WindowInsetsController ic=getWindow().getInsetsController();
  if(ic!=null)ic.setSystemBarsAppearance(dark?0:24,24);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);scroll.setClipToPadding(false);
  scroll.setOnApplyWindowInsetsListener((v,i)->{Insets r=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(r.left,r.top,r.right,r.bottom);return i;});
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(22),dp(18),dp(28));scroll.addView(root);
  label(root,"Origin Enhance",32,ink,0);
  label(root,"ジェスチャーと検索",15,sub,4);
  LinearLayout p=panel(card);
  label(p,"かこって検索",22,ink,0);
  toggle=new Switch(this);toggle.setText("ホームバーを長押し");toggle.setTextSize(16);toggle.setTextColor(ink);toggle.setThumbTintList(ColorStateList.valueOf(onAccent));toggle.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,sub}));add(p,toggle,50,8);
  label(p,"縦画面でバー中央を押し続けます。指を動かすと取り消します。",14,sub,0);
  ms=getPreferences(0).getInt("hold",520);
  duration=label(p,"長押し時間　"+ms+" ミリ秒",15,ink,16);
  slider=new SeekBar(this);slider.setMax(85);slider.setProgress((ms-350)/10);slider.setContentDescription("長押し時間");slider.setProgressTintList(ColorStateList.valueOf(accent));slider.setThumbTintList(ColorStateList.valueOf(accent));add(p,slider,44,0);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){ms=350+n*10;duration.setText("長押し時間　"+ms+" ミリ秒");if(user){getPreferences(0).edit().putInt("hold",ms).apply();ui.removeCallbacks(update);ui.postDelayed(update,250);}}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
  toggle.setOnCheckedChangeListener((v,on)->{
   if(updating)return;
   setToggle(!on);
   if(on)new AlertDialog.Builder(this).setTitle("長押し検知をオンにしますか？").setMessage("Shizuku で全画面のタッチを読み取り、バー中央からの長押しを判定します。入力や座標は記録・送信しません。検索時は Google が画面情報を取得する場合があります。アプリを閉じても検知は続き、オフにすると停止します。").setNegativeButton("キャンセル",null).setPositiveButton("オンにする",(d,w)->request(2)).show();
   else request(3);
  });
  button(p,"かこって検索を試す",true,v->{moveTaskToBack(true);startActivity(new Intent(this,Circle.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION));});
  p=panel(card);
  label(p,"Gemini",22,ink,0);
  powerToggle=new Switch(this);powerToggle.setText("電源ボタンを長押し");powerToggle.setTextSize(16);powerToggle.setTextColor(ink);add(p,powerToggle,50,8);
  label(p,"ロック解除中に設定時間まで押すと、小Vを停止してGeminiを起動します。押し続けると純正の電源メニューが開きます。起動後の連打や音量操作では取り消せません。",14,sub,0);
  powerMs=getPreferences(0).getInt("powerHold",530);
  TextView powerLabel=label(p,"判定時間　"+powerMs+" ミリ秒",15,ink,16);
  powerTime=new SeekBar(this);powerTime.setMax(97);powerTime.setProgress((powerMs-530)/10);powerTime.setContentDescription("電源ボタンの判定時間");add(p,powerTime,44,0);
  powerTime.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){powerMs=530+10*n;powerLabel.setText("判定時間　"+powerMs+" ミリ秒");if(user){getPreferences(0).edit().putInt("powerHold",powerMs).apply();ui.removeCallbacks(powerUpdate);ui.postDelayed(powerUpdate,250);}}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
  powerToggle.setOnCheckedChangeListener((v,on)->{if(updating)return;updating=true;powerToggle.setChecked(!on);updating=false;request(on?5:6);});
  gem=button(p,"アシスタントを開く",false,v->{moveTaskToBack(true);request(4);});
  p=panel(card);
  label(p,"Shizuku",20,ink,0);
  status=label(p,"接続を確認しています",14,sub,6);
  connect=button(p,"Shizuku に接続",false,v->check(true));
  label(root,"長押し検知とアシスタント起動には Shizuku を使用します。端末の再起動後は再接続が必要です。",13,sub,16);
  setContentView(scroll);offline("未接続");
  Shizuku.addRequestPermissionResultListener(grant);Shizuku.addBinderDeadListener(dead);Shizuku.addBinderReceivedListenerSticky(ready);
 }
 private final Runnable powerUpdate=()->{if(powerToggle.isChecked())request(5);};
 private final Runnable update=()->{if(toggle.isChecked())request(2);};
 void setToggle(boolean on){updating=true;toggle.setChecked(on);updating=false;}
 void offline(String msg){service=null;binding=false;setToggle(false);toggle.setEnabled(false);updating=true;powerToggle.setChecked(false);powerToggle.setEnabled(false);updating=false;gem.setEnabled(false);gem.setAlpha(.5f);status.setText(msg);connect.setVisibility(View.VISIBLE);}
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
 public void onServiceConnected(ComponentName n,IBinder s){binding=false;service=s;request(1);}
 public void onServiceDisconnected(ComponentName n){offline("検知は停止しています");}
 void request(int cmd){
  if(service==null)return;
  Parcel data=Parcel.obtain(),reply=Parcel.obtain();
  try{
   data.writeInterfaceToken(Bar.PKG);data.writeInt(cmd==5?powerMs:ms);
   if(!service.transact(cmd,data,reply,0))throw new RemoteException();
   reply.readException();int value=reply.readInt();int power=reply.readInt();
   if(power>0)powerTime.setProgress((power-530)/10);updating=true;powerToggle.setChecked(power>0);powerToggle.setEnabled(true);updating=false;
   if(value>0)slider.setProgress((value-350)/10);
   setToggle(value>0);toggle.setEnabled(true);gem.setEnabled(true);gem.setAlpha(1f);connect.setVisibility(View.GONE);
   status.setText(value>0||power>0?"接続済み　•　長押しを検知中":"接続済み　•　検知オフ");
   
  }catch(IllegalStateException e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}
   catch(Exception e){offline("接続を再確認してください");}
  finally{data.recycle();reply.recycle();}
 }
 protected void onResume(){super.onResume();check(false);}
 protected void onDestroy(){
  ui.removeCallbacksAndMessages(null);
  Shizuku.removeBinderReceivedListener(ready);Shizuku.removeBinderDeadListener(dead);Shizuku.removeRequestPermissionResultListener(grant);
  try{if(service!=null||binding)Shizuku.unbindUserService(args,this,!toggle.isChecked()&&!powerToggle.isChecked());}catch(Exception ignored){}
  super.onDestroy();
 }
}



