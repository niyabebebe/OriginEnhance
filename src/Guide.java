package local.origin.enhance;

import android.app.AlertDialog;
import android.content.Intent;
import android.widget.*;

final class Guide {
 static final String[] titles={"はじめに","Shizuku","Google","プリインストール","通知とバッテリー","Gemini","電源2回押し","音量ボタン","カメラモード","Origin Player","バックアップ","診断結果"};
 static final String[] tips={
  "必要な機能だけ設定してください。閉じてもこの手順から再開できます。",
  "Shizuku を起動して接続してください。端末の再起動後は再接続と検知状態の確認が必要です。",
  "Google アプリと既定のアシスタントを確認してください。Gemini とかこって検索は実際に操作して確認します。",
  "一覧は確認専用です。削除や無効化は行いません。",
  "通知が必要なアプリを選んでください。電力消費が増える場合があります。通知の到着は保証されません。",
  "メイン画面で電源長押しを有効にします。小Vの他の処理も終了する場合があります。",
  "ウォレットの起動先を使います。既定アプリは自動で変更しません。",
  "2回押しで実行し、音量は押す前に戻ります。同時押しは対象外です。",
  "撮影中の設定の自動切り替えには未対応です。",
  "右下のジェスチャーを確認します。変更前に現在の割り当てを確認してください。",
  "保存先を選びます。端末側の権限や既定アプリは含まれません。",
  "手順の完了だけでは動作確認はできません。メイン画面の各スイッチと実際の操作を確認してください。"};
 static void open(Features f){
  int i=f.prefs.getInt("step",0);
  step(f,i>=0&&i<titles.length?i:0);
 }
 static void step(Features f,int i){
  Main m=f.m;
  f.prefs.edit().putInt("step",i).apply();
  LinearLayout l=f.column();
  m.label(l,tips[i],16,f.ink,8);
  if(i==1||i==2||i==11){
   String google="未検出";
   try{google=f.pm.getApplicationInfo("com.google.android.googlequicksearchbox",0).enabled?"有効":"無効";}catch(Exception ignored){}
   m.label(l,"Shizuku  "+(m.connected()?"接続中":"未接続")+"\nGoogle  "+google+"（機能は未確認）",15,f.sub,12);
  }
  switch(i){
   case 1:m.button(l,"接続する",false,v->m.check(true));break;
   case 2:m.button(l,"アシスタントの設定",false,v->launch(f,new Intent("android.settings.VOICE_INPUT_SETTINGS")));break;
   case 3:case 4:m.button(l,"一覧を開く",false,v->new Packages(f,i==3).show());break;
   case 6:m.button(l,"カメラの設定",false,v->f.cameraOptions());break;
   case 7:m.button(l,"音量の設定",false,v->f.volumeOptions());break;
   case 9:m.button(l,"割り当てを確認",false,v->Player.show(f));break;
   case 10:m.button(l,"保存と復元",false,v->m.backup.show());break;
  }
  AlertDialog.Builder b=new AlertDialog.Builder(m).setTitle((i+1)+" / 12　"+titles[i]).setView(f.scroll(l))
    .setPositiveButton(i==11?"完了":"次へ",(d,w)->{if(i==11)f.prefs.edit().putInt("step",0).apply();else step(f,i+1);})
    .setNegativeButton("中断",null);
  if(i>0)b.setNeutralButton("最初から",(d,w)->step(f,0));
  else b.setNeutralButton("診断へスキップ",(d,w)->step(f,11));
  b.show();
 }
 static void launch(Features f,Intent intent){
  try{f.m.startActivity(intent);}catch(Exception e){f.info("開けません","対応するアプリが見つかりません。");}
 }

 /** Shown once on models that were never checked. */
 static void untested(Main m){
  new AlertDialog.Builder(m).setTitle("この機種は動作未確認です")
   .setMessage("確認できているのは中国版 X200 Pro だけです。使えない機能や、思わぬ動作があるかもしれません。\n\n機能は1つずつオンにして試し、おかしいときはオフにしてください。通知とバッテリーの一括変更は、この機種では使えません。\n\n動いた機能があれば、GitHub の Issues で教えてください。")
   .setPositiveButton("わかった",(d,i)->m.getPreferences(0).edit().putBoolean("untested",true).apply())
   .setNeutralButton("報告ページを開く",(d,i)->{try{m.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/niyabebebe/OriginEnhance/issues")));}catch(Exception e){android.widget.Toast.makeText(m,"ブラウザを開けません",android.widget.Toast.LENGTH_LONG).show();}})
   .setCancelable(false).show();
 }
 static void news(Features f,Button button){
  new AlertDialog.Builder(f.m).setTitle("0.6.1").setItems(new String[]{"0.6.1　他の vivo 機種でも試せるように（動作未確認）","0.6.0　選んだゲームでフレーム生成（実験中）","Android 17（OriginOS 7）に対応","電源長押しで小Vも起動する問題を修正","かこって検索から戻るとホームになる問題を修正","0.5.0　Shizuku の自動開始と、検知の自動再開","音量2回押しのあと元の音量に戻す（長押しは廃止）","右下スワイプの Origin Player を切り替え","UI をカード・バッジ中心に見やすく刷新","通知とバッテリー一括最適化を高速化（直接起動・一覧使い回し）","電源2回押しでカメラ / 音量ボタン","0.3.0　電源長押し中にGeminiを起動"},(d,i)->{
   switch(i){case 1:Frame.show(f);break;case 0:case 2:case 3:case 4:break;case 5:case 6:new Packages(f,false).show();break;case 7:f.cameraOptions();break;default:step(f,5);}
  }).setPositiveButton("閉じる",null).show();
  f.prefs.edit().putBoolean("read18",true).apply();
  if(button!=null)button.setText("更新履歴");
 }
}
