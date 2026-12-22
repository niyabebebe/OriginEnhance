package local.origin.enhance;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.widget.*;
import java.io.*;
import org.json.*;

final class Backup {
 final Features f;
 final Main m;
 Backup(Features host){f=host;m=f.m;}
 void show(){
  new AlertDialog.Builder(m).setTitle("アプリ設定のバックアップ")
   .setMessage("長押し時間、音量の割り当て、カメラ候補設定をJSONに保存します。OS設定、入力監視の稼働状態、通知設定、アプリ一覧は含みません。同じ機種・ビルドで使用してください。")
   .setPositiveButton("書き出す",(d,w)->choose(true)).setNeutralButton("読み込む",(d,w)->choose(false)).setNegativeButton("戻る",null).show();
 }
 void choose(boolean export){
  Intent i=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
  if(export)i.putExtra(Intent.EXTRA_TITLE,"OriginEnhance.json");
  try{m.startActivityForResult(i,export?711:712);}catch(Exception e){f.info("ファイルを開けません",e.toString());}
 }
 JSONObject snapshot()throws Exception{
  JSONObject o=new JSONObject().put("format",1).put("version","0.4.0-dev3").put("date",System.currentTimeMillis())
   .put("model",Build.MODEL).put("os",Build.VERSION.RELEASE).put("build",Build.DISPLAY)
   .put("hold",m.getPreferences(0).getInt("hold",520)).put("powerHold",m.getPreferences(0).getInt("powerHold",530));
  for(String k:new String[]{"camera","awake","asleep","locked"})o.put(k,f.prefs.getBoolean(k,!"camera".equals(k)));
  o.put("target",f.prefs.getString("target","com.android.camera"));
  for(int i=0;i<5;i++)o.put("volume"+i,f.prefs.getInt("volume"+i,0));
  return o;
 }
 int number(JSONObject o,String k,int min,int max,int step)throws Exception{
  Object n=o.get(k);
  if(!(n instanceof Integer)||(int)n<min||(int)n>max||((int)n-min)%step!=0)throw new IOException(k);
  return (int)n;
 }
 void validate(JSONObject o)throws Exception{
  number(o,"format",1,1,1);number(o,"hold",350,1200,10);number(o,"powerHold",530,1500,10);
  if(o.length()!=18||!Build.MODEL.equals(o.get("model"))||!Build.DISPLAY.equals(o.get("build"))||
     !Build.VERSION.RELEASE.equals(o.get("os"))||!("0.4.0-dev3".equals(o.get("version"))||"0.4.0-dev2".equals(o.get("version"))||"0.4.0-dev".equals(o.get("version")))||!(o.get("date") instanceof Number))throw new IOException("形式または端末情報が一致しません");
  for(int i=0;i<5;i++)number(o,"volume"+i,0,i==4?1:5,1);
  for(String k:new String[]{"camera","awake","asleep","locked"})if(!(o.get(k) instanceof Boolean))throw new IOException(k);
  String id=(String)o.get("target");
  if(!id.matches("[a-zA-Z0-9_.]+")||f.pm.resolveActivity(new Intent("android.media.action.STILL_IMAGE_CAMERA").setPackage(id),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)==null)throw new IOException("カメラを確認できません");
 }
 void result(int code,Uri uri){
  if(!"content".equals(uri.getScheme()))return;
  new Thread(()->{
   try{
    JSONObject old=snapshot();
    if(code==711){
     try(OutputStream out=m.getContentResolver().openOutputStream(uri,"wt")){out.write(old.toString(2).getBytes("UTF-8"));}
     m.runOnUiThread(()->{if(!m.isDestroyed())f.info("保存しました","選択したファイルに書き出しました。");});return;
    }
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    try(InputStream in=m.getContentResolver().openInputStream(uri)){
     byte[] b=new byte[1024];int n;
     while((n=in.read(b))!=-1){if(bytes.size()+n>16384)throw new IOException("サイズ超過");bytes.write(b,0,n);}
    }
    JSONObject o=new JSONObject(bytes.toString("UTF-8"));validate(o);
    m.runOnUiThread(()->{if(!m.isDestroyed())preview(old,o);});
   }catch(Exception e){m.runOnUiThread(()->{if(!m.isDestroyed())f.info("処理失敗",e.toString());});}
  }).start();
 }
 void preview(JSONObject old,JSONObject o){
  LinearLayout l=f.column();
  m.label(l,"変更するグループを選択してください。音量の設定は次回「適用」時に反映します。長押しは検知停止中に復元できます。",14,f.sub,0);
  CheckBox timing=f.option(l,"長押し時間",false),camera=f.option(l,"カメラ候補と画面条件",false),volume=f.option(l,"音量の割り当て",false);
  for(java.util.Iterator<String> it=o.keys();it.hasNext();){
   String k=it.next();if(!"date".equals(k)&&!old.opt(k).equals(o.opt(k)))m.label(l,k+"   "+old.opt(k)+" → "+o.opt(k),14,f.ink,6);
  }
  new AlertDialog.Builder(m).setTitle("復元の確認").setView(f.scroll(l)).setNegativeButton("戻る",null).setPositiveButton("選択分を復元",(d,w)->{
   try{
    if(timing.isChecked()&&(!m.connected()||m.toggle.isChecked()||m.powerToggle.isChecked()))throw new IOException("Shizuku 接続後に両方の検知を停止してください");
    if(camera.isChecked())f.saveCamera(o.getBoolean("camera"),o.getBoolean("awake"),o.getBoolean("asleep"),o.getBoolean("locked"),o.getString("target"));
    if(volume.isChecked()){
     SharedPreferences.Editor edit=f.prefs.edit();for(int i=0;i<5;i++)edit.putInt("volume"+i,o.getInt("volume"+i));edit.apply();
    }
    if(timing.isChecked())m.getPreferences(0).edit().putInt("hold",o.getInt("hold")).putInt("powerHold",o.getInt("powerHold")).apply();
    m.recreate();
   }catch(Exception e){f.info("復元失敗",e.toString());}
  }).show();
 }
}
