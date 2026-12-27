package local.origin.enhance;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Frame interpolation done by the display hardware. The OS applies it to one foreground process. */
final class Frame {
 static final String KEY="gamecube_frame_interpolation",OFF="0:-1:0:0:0";
 static final int[][] RATES={{60,120},{45,90}};

 /** Runs in the Shizuku helper. A source rate of 0 turns interpolation off. */
 static String run(int pid,int from,int to)throws Exception{
  String value=OFF;
  if(from!=0){
   boolean known=false;
   for(int[] r:RATES)known|=r[0]==from&&r[1]==to;
   if(!known||pid<=0)throw new IllegalArgumentException("対応していない組み合わせです");
   value="1:3:"+pid+":"+from+":"+to;
  }
  // OriginOS drops "settings put"; "content" needs the colons inside the value escaped.
  new ProcessBuilder("/system/bin/content","insert","--uri","content://settings/system","--bind","name:s:"+KEY,"--bind","value:s:"+value.replace(":","\\:"))
   .redirectErrorStream(true).redirectOutput(new File("/dev/null")).start().waitFor();
  if(!value.equals(Bar.secure("get","system",KEY)))throw new IllegalStateException("設定を書き込めませんでした");
  return value;
 }

 /** Moves a pattern at a fixed low rate, so only the display can make it look smoother. */
 static final class Pattern extends View implements Choreographer.FrameCallback {
  int rate=60;
  private long shown=-1;
  private boolean live;
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Pattern(Context c){super(c);p.setTypeface(Typeface.DEFAULT_BOLD);}
  @Override protected void onAttachedToWindow(){super.onAttachedToWindow();live=true;Choreographer.getInstance().postFrameCallback(this);}
  @Override protected void onDetachedFromWindow(){live=false;super.onDetachedFromWindow();}
  @Override public void doFrame(long now){
   if(!live)return;
   long i=now/1000*rate/1000000;
   if(i!=shown){shown=i;invalidate();}
   Choreographer.getInstance().postFrameCallback(this);
  }
  @Override protected void onDraw(Canvas c){
   c.drawColor(0xFF101418);
   int w=getWidth(),h=getHeight(),step=w/3,band=h/4;
   for(int row=0;row<4;row++){
    float speed=w*(0.5f+0.25f*row);
    float x=(float)((shown/(double)rate*speed)%step);
    for(int k=-1;k<4;k++){
     float left=k*step+x;
     p.setColor(row%2==0?0xFF4C8DFF:0xFFFFB347);
     c.drawRect(left,row*band+band*0.15f,left+step*0.12f,row*band+band*0.85f,p);
     p.setColor(0xFFFFFFFF);p.setTextSize(band*0.3f);
     c.drawText("A8",left+step*0.3f,row*band+band*0.6f,p);
    }
   }
  }
 }

 private static String label(String rate){return rate==null?"オフ":rate.replace(":"," → ")+" fps";}
 /** The choices as the helper reads them. */
 static String saved(Main m){
  StringBuilder b=new StringBuilder();
  for(Map.Entry<String,?> x:m.getSharedPreferences("frame",0).getAll().entrySet())b.append(x.getKey()).append('=').append(x.getValue()).append(';');
  return b.toString();
 }

 static void show(Features f){
  Main m=f.m;UiKit ui=m.uiKit;
  android.content.SharedPreferences sp=m.getSharedPreferences("frame",0);
  LinearLayout root=new LinearLayout(m);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(ui.bg);
  root.setPadding(ui.dp(16),ui.dp(12),ui.dp(16),ui.dp(18));
  LinearLayout info=ui.card(root,0);
  ui.text(info,"選んだアプリを開くと、画面側で動きを補って滑らかにします。離れるとオフに戻ります。",13,ui.sub,false,0);
  ui.text(info,"ゲーム側の設定も同じ fps（60 または 45）に合わせてください。それより速く描くゲームでは効果がありません。補うぶん、操作の遅れや輪郭の乱れ、発熱が増えることがあります。",12,ui.sub,false,8);
  ui.button(info,"見え方を試す",false,10,v->test(f));
  PackageManager pm=m.getPackageManager();
  List<ResolveInfo> found=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
  TreeMap<String,String> games=new TreeMap<>(),others=new TreeMap<>();
  for(ResolveInfo r:found){
   android.content.pm.ApplicationInfo a=r.activityInfo.applicationInfo;
   if(a.packageName.equals(m.getPackageName()))continue;
   String name=a.loadLabel(pm)+"\n"+a.packageName;
   (a.category==android.content.pm.ApplicationInfo.CATEGORY_GAME||(a.flags&android.content.pm.ApplicationInfo.FLAG_IS_GAME)!=0||sp.contains(a.packageName)?games:others).put(name,a.packageName);
  }
  ui.section(root,"ゲームと選択中のアプリ",14);
  LinearLayout one=ui.card(root,0);fill(f,one,games);
  if(games.isEmpty())ui.text(one,"見つかりませんでした",13,ui.sub,false,0);
  ui.section(root,"そのほかのアプリ",14);
  LinearLayout two=ui.card(root,0);
  ui.button(two,"一覧を表示（"+others.size()+"）",false,0,v->{two.removeAllViews();fill(f,two,others);});
  ui.showSheet(new AlertDialog.Builder(m).setTitle("フレーム生成").setView(ui.scroll(root)).setPositiveButton("閉じる",null),true);
 }
 private static void fill(Features f,LinearLayout card,Map<String,String> apps){
  Main m=f.m;UiKit ui=m.uiKit;
  android.content.SharedPreferences sp=m.getSharedPreferences("frame",0);
  for(Map.Entry<String,String> x:apps.entrySet()){
   String pkg=x.getValue(),name=x.getKey().substring(0,x.getKey().lastIndexOf('\n'));
   Button[] b=new Button[1];
   b[0]=ui.button(card,name+"　"+label(sp.getString(pkg,null)),sp.contains(pkg),6,v->{
    String[] items=new String[RATES.length+1];items[0]="オフ";int now=0;
    for(int i=0;i<RATES.length;i++){String r=RATES[i][0]+":"+RATES[i][1];items[i+1]=label(r);if(r.equals(sp.getString(pkg,null)))now=i+1;}
    new AlertDialog.Builder(m).setTitle(name).setSingleChoiceItems(items,now,(d,w)->{
     d.dismiss();
     if(w==0)sp.edit().remove(pkg).apply();else sp.edit().putString(pkg,RATES[w-1][0]+":"+RATES[w-1][1]).apply();
     b[0].setText(name+"　"+label(sp.getString(pkg,null)));
     new Thread(()->{
      String fail=null;
      try{m.frames(saved(m));}catch(Exception e){fail=e.getMessage();}
      String message=fail;
      if(message!=null)m.runOnUiThread(()->{if(!m.isFinishing()&&!m.isDestroyed())f.info("フレーム生成","選択は保存しましたが、まだ反映できていません："+message);});
     },"FrameApps").start();
    }).setNegativeButton("キャンセル",null).show();
   });
  }
 }

 static void test(Features f){
  Main m=f.m;UiKit ui=m.uiKit;
  LinearLayout root=new LinearLayout(m);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xFF101418);
  root.setPadding(ui.dp(12),ui.dp(44),ui.dp(12),ui.dp(28));
  Pattern pattern=new Pattern(m);
  TextView state=new TextView(m);state.setTextColor(0xFFFFFFFF);state.setTextSize(16);
  root.addView(state);
  root.addView(pattern,new LinearLayout.LayoutParams(-1,0,1));
  final int[] pick={0};final boolean[] on={false},closed={false};
  final Dialog d=new Dialog(m,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
  Button rate=new Button(m),toggle=new Button(m),close=new Button(m);
  final Runnable apply=()->{
   int[] r=RATES[pick[0]];
   pattern.rate=r[0];
   WindowManager.LayoutParams a=d.getWindow().getAttributes();a.preferredRefreshRate=r[1];d.getWindow().setAttributes(a);
   rate.setText("組み合わせ："+r[0]+" → "+r[1]);
   toggle.setText(on[0]?"フレーム生成をオフにする":"フレーム生成をオンにする");
   state.setText((on[0]?"フレーム生成：オン":"フレーム生成：オフ")+"　模様は"+r[0]+"fpsで動いています");
   boolean want=on[0];
   new Thread(()->{
    String fail=null;
    try{synchronized(Frame.class){m.frame(want&&!closed[0]?r[0]:0,r[1]);}}catch(Exception e){fail=e.getMessage();}
    String message=fail;
    if(message!=null)m.runOnUiThread(()->{if(!closed[0]){on[0]=false;state.setText("切り替えられませんでした："+message);toggle.setText("フレーム生成をオンにする");}});
   },"FrameTest").start();
  };
  rate.setOnClickListener(v->{pick[0]=(pick[0]+1)%RATES.length;apply.run();});
  toggle.setOnClickListener(v->{on[0]=!on[0];apply.run();});
  close.setText("閉じる");close.setOnClickListener(v->d.dismiss());
  root.addView(toggle);root.addView(rate);root.addView(close);
  d.setContentView(root);
  d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  m.leave=d::dismiss;
  d.setOnDismissListener(x->{
   closed[0]=true;m.leave=null;
   new Thread(()->{try{synchronized(Frame.class){m.frame(0,0);}}catch(Exception ignored){}},"FrameOff").start();
  });
  apply.run();d.show();
 }
}