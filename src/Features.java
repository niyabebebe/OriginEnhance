package local.origin.enhance;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;

final class Features {
 final Main m;
 final LinearLayout root;
 final SharedPreferences prefs;
 final PackageManager pm;
 final ComponentName camera;
 final int ink,sub;

 Features(Main a,LinearLayout container,int text,int secondary,int card){
  m=a;root=container;ink=text;sub=secondary;
  pm=m.getPackageManager();prefs=m.getSharedPreferences("features",0);
  camera=new ComponentName(m,CameraTrampoline.class);
  m.backup=new Backup(this);
 }

 void showPrimary(){
  UiKit ui=m.uiKit;
  ui.section(root,"通知とバッテリー",16);
  LinearLayout card=ui.card(root,0);
  ui.row(card,"⚡",ui.tint,ui.accent,
   "通知とバッテリー",
   "自動起動・連携起動・ポップアップ・電力を高速一括最適化",
   "高速化",4,v->new Packages(this,false).show());
  if(!Flavor.ISLAND)return;
  ui.divider(card);
  boolean on=IslandListener.enabled(m);
  ui.row(card,"🏝",ui.tint,ui.accent,
   "ライブ通知","通話・ナビ・確認コード・通知を画面上部の島に表示",on?"オン":null,on?2:0,v->islandOptions());
 }

 void islandOptions(){
  SharedPreferences sp=m.getSharedPreferences(IslandListener.PREFS,0);
  LinearLayout l=column();
  CheckBox en=option(l,"ライブ通知を有効にする",sp.getBoolean("enabled",false));
  CheckBox gen=option(l,"通常の通知",sp.getBoolean("generic",true));
  TextView mu=new TextView(m);mu.setTextColor(sub);mu.setTextSize(13);mu.setText("音楽は OriginGhostPlayer が純正アニメーションで表示します");l.addView(mu);
  CheckBox cal=option(l,"通話",sp.getBoolean("call",true));
  CheckBox nav=option(l,"ナビゲーション",sp.getBoolean("nav",true));
  CheckBox code=option(l,"確認コード（タップでコピー）",sp.getBoolean("code",false));
  TextView st=new TextView(m);st.setTextColor(sub);st.setTextSize(13);
  String listener=android.provider.Settings.Secure.getString(m.getContentResolver(),"enabled_notification_listeners");
  boolean access=listener!=null&&listener.contains(m.getPackageName());
  boolean post=m.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
  st.setText("通知へのアクセス："+(access?"許可済み":"未許可")+"\n通知の投稿権限："+(post?"許可済み":"未許可")
   +"\n島の許可："+Island.grantState+"\nOSの判定："+sp.getString("result","なし"));
  st.setPadding(0,m.dp(10),0,0);l.addView(st);
  Button a=new Button(m);a.setText("通知へのアクセス設定を開く");
  a.setOnClickListener(v->m.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));l.addView(a);
  Button b=new Button(m);b.setText("通知の投稿を許可");
  b.setOnClickListener(v->m.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7));l.addView(b);
  Button ap=new Button(m);ap.setText("アプリごとの許可");ap.setOnClickListener(v->islandApps());l.addView(ap);
  Button ts=new Button(m);ts.setText("テスト表示");
  ts.setOnClickListener(v->new AlertDialog.Builder(m).setTitle("テスト表示").setItems(new String[]{"テスト：通知","テスト：通話","テスト：ナビ","テスト：確認コード"},(d,w)->IslandControl.sample(m,w)).show());l.addView(ts);
  Button lg=new Button(m);lg.setText("転送ログ");
  lg.setOnClickListener(v->{String s=sp.getString("log","");new AlertDialog.Builder(m).setTitle("転送ログ").setMessage(s.isEmpty()?"まだ記録がありません":s).setPositiveButton("閉じる",null).setNegativeButton("消去",(d,w)->sp.edit().remove("log").apply()).show();});l.addView(lg);
  ScrollView sc=new ScrollView(m);sc.addView(l);
  new AlertDialog.Builder(m).setTitle("ライブ通知").setView(sc).setNegativeButton("閉じる",null)
   .setPositiveButton("保存",(d,w)->{
    sp.edit().putBoolean("enabled",en.isChecked()).putBoolean("generic",gen.isChecked())
     .putBoolean("call",cal.isChecked()).putBoolean("nav",nav.isChecked()).putBoolean("code",code.isChecked()).apply();
    Island.grantScenes(m);
   }).show();
 }

 /** OriginOS hides other apps from us until its own app-list switch is turned on. */
 void askAppList(){
  new AlertDialog.Builder(m).setTitle("アプリ一覧を読み取れません")
   .setMessage("権限画面の一番下にある「インストール済みアプリのリストにアクセス」をオンにしてから、もう一度開いてください。")
   .setNegativeButton("閉じる",null).setPositiveButton("権限画面を開く",(d,w)->{
    try{m.startActivity(new Intent("permission.intent.action.softPermissionDetail").setPackage("com.vivo.permissionmanager").putExtra("packagename",m.getPackageName()));}
    catch(RuntimeException e){m.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+m.getPackageName())));}
   }).show();
 }

 /** Per-app allow list: checked apps are forwarded to the island. */
 private void islandApps(){
  SharedPreferences sp=m.getSharedPreferences(IslandListener.PREFS,0);
  PackageManager pm=m.getPackageManager();
  java.util.TreeMap<String,String> apps=new java.util.TreeMap<>();
  for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   String p=r.activityInfo.packageName;
   if(!p.equals(m.getPackageName()))apps.put(r.activityInfo.applicationInfo.loadLabel(pm)+"\n"+p,p);
  }
  for(String p:sp.getStringSet("seenPkgs",new java.util.HashSet<>()))if(!apps.containsValue(p))
   try{apps.put(pm.getApplicationInfo(p,0).loadLabel(pm)+"\n"+p,p);}catch(Exception ignored){}
  if(apps.size()<2){askAppList();return;}
  String[] pk=apps.values().toArray(new String[0]),names=new String[pk.length];
  java.util.Set<String> denied=new java.util.HashSet<>(sp.getStringSet("denied",new java.util.HashSet<>()));
  boolean[] on=new boolean[pk.length];int i=0;
  for(String s:apps.keySet()){names[i]=s.substring(0,s.lastIndexOf((char)10));on[i]=!denied.contains(pk[i]);i++;}
  new AlertDialog.Builder(m).setTitle("ライブ通知を出すアプリ").setMultiChoiceItems(names,on,(d,w,c)->{if(c)denied.remove(pk[w]);else denied.add(pk[w]);})
   .setNegativeButton("キャンセル",null).setPositiveButton("保存",(d,w)->sp.edit().putStringSet("denied",denied).apply()).show();
 }

 void showSecondary(LinearLayout gestureCard){
  UiKit ui=m.uiKit;
  ui.divider(gestureCard);
  ui.row(gestureCard,"📷",ui.elevated,ui.ink,
   "電源2回押し • カメラ",
   "ウォレット起動先からカメラを素早く起動",null,0,v->cameraOptions());
  ui.divider(gestureCard);
  ui.row(gestureCard,"🔊",ui.elevated,ui.ink,
   "音量ボタン操作",
   m.volumeActive?"検知中（2回押しショートカット）":"メディア操作・アシスタントを割り当て",
   m.volumeActive?"動作中":null,1,v->volumeOptions());

  ui.section(root,"ツールと管理",16);
  LinearLayout toolCard=ui.card(root,0);
  ui.row(toolCard,"🎵",ui.elevated,ui.ink,
   "Origin Player","右下スワイプのジェスチャー割り当て",null,0,v->Player.show(this));
  ui.divider(toolCard);
  ui.row(toolCard,"🎞",ui.elevated,ui.ink,
   "フレーム生成（実験中）","選んだゲームの動きを画面側で補って滑らかに",null,0,v->Frame.show(this));
  ui.divider(toolCard);
  ui.row(toolCard,"📦",ui.elevated,ui.ink,
   "プリインストールの確認","システムアプリの一覧と分類（読み取り専用）",null,0,v->new Packages(this,true).show());
  ui.divider(toolCard);
  ui.row(toolCard,"🩺",ui.elevated,ui.ink,
   "セットアップと診断","権限・環境チェックと初期設定ガイド",null,0,v->Guide.open(this));
  ui.divider(toolCard);
  ui.row(toolCard,"💾",ui.elevated,ui.ink,
   "バックアップと復元","設定のエクスポートとインポート",null,0,v->m.backup.show());
  ui.divider(toolCard);
  boolean read=prefs.getBoolean("read17",false);
  ui.row(toolCard,"📝",ui.elevated,ui.ink,
   "更新履歴","0.6.0 の変更点を確認",read?null:"NEW",4,v->Guide.news(this,null));

  if(!prefs.contains("step"))root.post(()->{if(!m.isFinishing()&&!m.isDestroyed())Guide.open(this);});
 }

 void info(String title,String body){
  new AlertDialog.Builder(m).setTitle(title).setMessage(body).setPositiveButton("閉じる",null).show();
 }
 CheckBox option(LinearLayout l,String title,boolean checked){
  return m.uiKit.check(l,title,checked);
 }
 LinearLayout column(){
  LinearLayout l=new LinearLayout(m);l.setOrientation(LinearLayout.VERTICAL);
  int d=m.dp(14);l.setPadding(d,d,d,d);return l;
 }
 ScrollView scroll(LinearLayout l){return m.uiKit.scroll(l);}

 void volumeOptions(){
  UiKit ui=m.uiKit;
  LinearLayout l=column();
  l.setBackgroundColor(ui.bg);
  LinearLayout card=ui.card(l,0);
  ui.text(card,(m.volumeActive?"検知中":"停止中")+"  •  実験機能\n素早く2回押す（間隔300ms以内）と実行し、音量は押す前に戻します。1回押しと長押しは通常の音量調節です。",12,sub,false,0);
  String[] titles={null,"上 2回",null,"下 2回"};
  String[] actions={"なし","再生 / 一時停止","次の曲","前の曲","アシスタント","純正カメラ"};
  Spinner[] list=new Spinner[4];
  for(int i=1;i<4;i+=2){
   ui.text(card,titles[i],13,ink,true,10);
   list[i]=new Spinner(m);card.addView(list[i]);
   list[i].setAdapter(new ArrayAdapter<String>(m,android.R.layout.simple_spinner_dropdown_item,actions));
   list[i].setSelection(prefs.getInt("volume"+i,0));
  }
  ui.divider(card);
  CheckBox dark=option(card,"消灯時もメディア操作を許可",prefs.getInt("volume4",0)==1);
  ui.showSheet(new AlertDialog.Builder(m).setTitle("音量ボタン").setView(scroll(l)).setNegativeButton("戻る",null)
   .setNeutralButton("停止",(d,w)->{try{m.configureVolume(new int[5]);}catch(Exception e){info("停止失敗",e.toString());}})
   .setPositiveButton("適用",(d,w)->{
    int[] values=new int[5];for(int i=1;i<4;i+=2)values[i]=list[i].getSelectedItemPosition();
    values[4]=dark.isChecked()?1:0;
    try{m.configureVolume(values);SharedPreferences.Editor edit=prefs.edit();
     for(int i=0;i<5;i++)edit.putInt("volume"+i,values[i]);edit.apply();
    }catch(Exception e){info("適用失敗",e.toString());}
   }),false);
 }

 void cameraOptions(){
  UiKit ui=m.uiKit;
  LinearLayout l=column();
  l.setBackgroundColor(ui.bg);
  LinearLayout card=ui.card(l,0);
  boolean active=pm.getComponentEnabledSetting(camera)==1 && prefs.getBoolean("camera",false);
  CheckBox enable=option(card,"ウォレット起動先の候補に追加",active);
  ResolveInfo handler=pm.resolveActivity(new Intent("vivo.intent.action.NFC_BUS_SWINGSPLASH"),PackageManager.MATCH_DEFAULT_ONLY);
  String dest=handler==null||handler.activityInfo==null?"取得不可":handler.activityInfo.packageName;
  if("android".equals(dest))dest="選択画面または未確定";
  ui.text(card,"現在の起動先（参考）："+dest,13,ink,true,8);
  if("local.powercam".equals(dest))ui.button(card,"旧 PowerCamera のアプリ情報",false,8,v->Guide.launch(this,new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:local.powercam"))));
  ui.text(card,"OS側で電源2回押しのウォレットを有効にし、起動先でこのアプリを選択します。既定がある場合はそのアプリの既定を解除してください。",12,sub,false,6);
  ui.divider(card);
  CheckBox on=option(card,"点灯時",prefs.getBoolean("awake",true));
  CheckBox off=option(card,"消灯時",prefs.getBoolean("asleep",true));
  CheckBox lock=option(card,"ロック中も許可（純正セキュアカメラのみ）",prefs.getBoolean("locked",true));
  ui.text(card,"解除中のカメラ",13,ink,true,8);
  ArrayList<String> list=new ArrayList<>();list.add("com.android.camera");
  for(ResolveInfo r:pm.queryIntentActivities(new Intent("android.media.action.STILL_IMAGE_CAMERA"),PackageManager.MATCH_DEFAULT_ONLY))
   if(r.activityInfo.exported&&!list.contains(r.activityInfo.packageName))list.add(r.activityInfo.packageName);
  Spinner target=new Spinner(m);card.addView(target);
  target.setAdapter(new ArrayAdapter<String>(m,android.R.layout.simple_spinner_dropdown_item,list));
  target.setSelection(Math.max(0,list.indexOf(prefs.getString("target","com.android.camera"))));
  ui.showSheet(new AlertDialog.Builder(m).setTitle("電源2回押し • カメラ").setView(scroll(l)).setNegativeButton("キャンセル",null)
   .setPositiveButton("保存",(d,w)->{
    try{
     saveCamera(enable.isChecked(),on.isChecked(),off.isChecked(),lock.isChecked(),(String)target.getSelectedItem());
     info("保存しました","起動候補の設定を確認しました。実際の割り当てはOSで確認してください。");
    }catch(Exception e){info("保存失敗",e.toString());}
   }),false);
 }

 void saveCamera(boolean enabled,boolean on,boolean off,boolean locked,String target){
  int old=pm.getComponentEnabledSetting(camera),next=enabled?1:2;
  try{
   pm.setComponentEnabledSetting(camera,next,PackageManager.DONT_KILL_APP);
   if(pm.getComponentEnabledSetting(camera)!=next||!prefs.edit().putBoolean("camera",enabled)
     .putBoolean("awake",on).putBoolean("asleep",off).putBoolean("locked",locked).putString("target",target).commit())
    throw new IllegalStateException("設定を確認できません");
  }catch(RuntimeException e){pm.setComponentEnabledSetting(camera,old,PackageManager.DONT_KILL_APP);throw e;}
 }
}
