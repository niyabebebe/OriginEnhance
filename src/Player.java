package local.origin.enhance;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.widget.LinearLayout;

final class Player {
 static final String KEY="navigation_gesture_right_side",ON="side_back;side_music",OFF="side_back;side_none";

 private static final String MUSIC="com.vivo.musicwidgetmix";
 private static boolean linked(){
  try{
   java.lang.Process p=new ProcessBuilder("/system/bin/dumpsys","activity","services","com.vivo.upslide/.UpSlideService").redirectErrorStream(true).start();
   boolean found=false;
   try(java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))){
    String s;while((s=r.readLine())!=null)if(s.contains("ConnectionRecord{")&&s.contains(MUSIC))found=true;
   }
   return found;
  }catch(java.io.IOException e){return false;}
 }
 /** The swipe only works while the stock player is registered with UpSlide, which a reboot can leave undone. */
 private static String link(){
  if(linked()){android.util.Log.i("OEPlayer","already linked");return "ok";}
  try{
   new ProcessBuilder("/system/bin/am","broadcast","--user","0","-f","32","-a","com.vivo.action.REBIND_TO_UPSLIDE","-n",MUSIC+"/.receiver.WakeUpReceiver")
    .redirectErrorStream(true).redirectOutput(new java.io.File("/dev/null")).start().waitFor();
  }catch(Exception e){return "failed";}
  android.util.Log.i("OEPlayer","link requested");return "sent";
 }
 private static String read(){
  // Settings.Secure cannot be used here: this helper is not an app process the settings provider accepts.
  try{return Bar.secure("get","secure",KEY);}catch(Exception e){throw new IllegalStateException("設定を読み取れません");}
 }
 /** mode 0 read, 1 enable, 2 disable, 3 register the stock player again (only while enabled). */
 static String run(Context c,int mode){
  if(!OriginState.supported()||android.os.Process.myUid()!=2000)throw new IllegalStateException("未対応の端末または権限です");
  String old=read();
  if(!old.matches("side_back;side_(none|music|card|back)"))throw new IllegalStateException("右側の割り当てが未対応です："+(old.isEmpty()?"空":old));
  if(mode==0)return old;
  if(mode==3)return ON.equals(old)?link():"off";
  if(mode!=1&&mode!=2)throw new IllegalArgumentException();
  String next=mode==1?ON:OFF;
  if(mode==2&&!ON.equals(old))return old;
  if(!next.equals(old)){
   // OriginOS drops ordinary shell writes; the settings provider insert is accepted.
   try{
    new ProcessBuilder("/system/bin/content","insert","--uri","content://settings/secure","--bind","name:s:"+KEY,"--bind","value:s:"+next)
     .redirectErrorStream(true).redirectOutput(new java.io.File("/dev/null")).start().waitFor();
   }catch(Exception e){throw new IllegalStateException("書き込めませんでした");}
   if(!next.equals(read()))throw new IllegalStateException("書き込みが反映されませんでした");
  }
  if(mode==1)link();
  return next;
 }

 private static String reason(Exception e){return e.getMessage()==null?e.toString():e.getMessage();}

 static void show(Features f){
  Main m=f.m;
  UiKit ui=m.uiKit;
  LinearLayout root=new LinearLayout(m);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setBackgroundColor(ui.bg);
  root.setPadding(ui.dp(16),ui.dp(12),ui.dp(16),ui.dp(18));

  ui.section(root,"右下スワイプ",0);
  LinearLayout card=ui.card(root,0);
  String first=null,error=null;
  try{first=m.player(0);}catch(Exception e){error=reason(e);}
  if(first==null)ui.text(card,"取得できませんでした："+error,13,ui.sub,false,0);
  else{
   final String[] now={first};
   final boolean[] busy={false};
   final android.widget.Switch[] sw=new android.widget.Switch[1];
   final android.widget.TextView[] state=new android.widget.TextView[1];
   final android.widget.Button[] again=new android.widget.Button[1];
   final Runnable paint=()->{
    boolean on=ON.equals(now[0]);
    busy[0]=true;sw[0].setChecked(on);busy[0]=false;sw[0].setEnabled(true);
    state[0].setText(on?"オン：画面右下の端から内側へスワイプすると開きます":"オフ：右下のスワイプでは開きません");
    again[0].setVisibility(on?android.view.View.VISIBLE:android.view.View.GONE);
   };
   sw[0]=ui.switchRow(card,"右下スワイプで Origin Player","右上の「戻る」はそのままです",ON.equals(first),(v,on)->{
    if(busy[0])return;
    String old=now[0];
    // Keep the value from before Enhance's first change.
    if(!f.prefs.contains("playerBefore")&&!f.prefs.edit().putString("playerBefore",old).putString("playerBuild",Build.DISPLAY).commit()){paint.run();return;}
    sw[0].setEnabled(false);state[0].setText("切り替えています…");
    new Thread(()->{
     String fail=null;
     try{now[0]=m.player(on?1:2);}catch(Exception e){fail=reason(e);}
     String message=fail;
     m.runOnUiThread(()->{
      if(m.isFinishing()||m.isDestroyed())return;
      paint.run();
      if(message!=null)f.info("切り替えられませんでした",message);
      else f.prefs.edit().putString("playerLast",new java.util.Date()+"\n"+Build.MODEL+" / "+Build.DISPLAY+"\n"+old+" → "+now[0]).apply();
     });
    },"PlayerSwitch").start();
   });
   state[0]=ui.text(card,"",12,ui.sub,false,8);
   again[0]=ui.button(card,"開かないときは呼び直す",false,10,v->{
    v.setEnabled(false);
    new Thread(()->{
     String result;
     try{
      result=m.player(3);
      for(int i=0;i<5&&"sent".equals(result);i++){Thread.sleep(1000);result=m.player(3);}
     }catch(Exception e){result=reason(e);}
     String done=result;
     m.runOnUiThread(()->{
      if(m.isFinishing()||m.isDestroyed())return;
      v.setEnabled(true);
      f.info("Origin Player","ok".equals(done)?"準備できています。画面右下の端から内側へスワイプしてください。":"sent".equals(done)?"登録を確認できませんでした。少し待ってもう一度お試しください。":done);
     });
    },"PlayerLink").start();
   });
   paint.run();
  }

  ui.showSheet(new AlertDialog.Builder(m).setTitle("Origin Player")
   .setView(ui.scroll(root)).setPositiveButton("閉じる",null),false);
 }
}