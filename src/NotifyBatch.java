package local.origin.enhance;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.CheckBox;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class NotifyBatch {
 private static final AtomicBoolean busy=new AtomicBoolean();
 static void start(Packages p,CheckBox[] options,int mode){
  Main m=p.m;
  if(!m.connected()||!OriginState.tested()){p.f.info("利用不可",OriginState.tested()?"Shizuku の接続を確認してください。":"端末の設定を変えるため、確認済みの X200 Pro のビルドだけで使えます。");return;}
  boolean[] mask=new boolean[4];
  StringBuilder msg=new StringBuilder();
  for(int i=0;i<4;i++)if(mask[i]=options[i].isChecked())msg.append("• ").append(Packages.names[i]).append("\n");
  if(msg.length()==0){p.f.info("項目なし","設定項目を選択してください。");return;}
  List<Packages.Item> targets=new ArrayList<>();
  for(Packages.Item x:p.items)if(p.selected.contains(x.id)){
   targets.add(x);msg.append("\n").append(x.label).append(" (").append(x.id).append(")");
  }
  msg.append("\n\n純正の一覧画面を使い回して高速に処理します。終了まで画面を操作せず、ロックしないでください。");
  if(mode==Optimize.APPLY)msg.append("\n選択項目を許可へ変更します（変更前の値は自動保存）。電池消費が増える場合があり、通知到達は保証されません。");
  if(mode==Optimize.RESTORE)msg.append("\n保存済みの元の値へ復元します。");
  new AlertDialog.Builder(m).setTitle(new String[]{"状態を取得","一括最適化","選択分を復元"}[mode])
   .setMessage(msg).setNegativeButton("中止",null).setPositiveButton("実行",(d,w)->{
    if(!busy.compareAndSet(false,true)){p.f.info("実行中","完了までお待ちください。");return;}
    new Thread(()->run(p,targets,mask,mode),"OriginBatch").start();
   }).show();
 }
 static void run(Packages p,List<Packages.Item> targets,boolean[] mask,int mode){
  Main m=p.m;
  StringBuilder log=new StringBuilder();
  long t0=System.currentTimeMillis();
  try{
   SharedPreferences prefs=m.getSharedPreferences("origin_restore",0);
   int n=targets.size();
   long[] installs=new long[n];
   String[][] keys=new String[n][4];
   int[][] values=new int[n][4];
   String[][] results=new String[n][4];
   for(int a=0;a<n;a++){
    Packages.Item x=targets.get(a);
    installs[a]=p.f.pm.getPackageInfo(x.id,0).firstInstallTime;
    for(int j=0;j<4;j++){
     keys[a][j]=Build.DISPLAY+"/"+x.id+"/"+x.app.uid+"/"+installs[a]+"/"+j;
     values[a][j]=-1;
    }
   }
   m.optimizeBatch(targets,installs,mask,mode,prefs,keys,values,results);
   for(int a=0;a<n;a++){
    Packages.Item x=targets.get(a);
    log.append(x.label).append(" (").append(x.id).append(")\n");
    for(int j=0;j<4;j++)if(mask[j]){
     log.append("  ").append(Packages.names[j]).append("：").append(results[a][j]==null?"未処理":results[a][j]).append("\n");
    }
   }
   long sec=Math.max(1,(System.currentTimeMillis()-t0+500)/1000);
   log.append("\n所要時間：約 ").append(sec).append(" 秒");
   m.runOnUiThread(()->{
    for(int a=0;a<n;a++){
     Packages.Item x=targets.get(a);
     for(int j=0;j<4;j++)if(mask[j]&&values[a][j]!=-1)x.state[j]=Optimize.describe(j,values[a][j]);
    }
    p.notifyDataSetChanged();
   });
  }catch(Exception e){
   String msg=e.getMessage();
   log.append("中断しました").append(msg!=null&&!msg.isEmpty()?"（"+msg+"）":"").append("。画面・権限・接続を確認してください。未確認の変更は再取得し、必要に応じて復元してください。");
  }finally{
   busy.set(false);
   m.runOnUiThread(()->{if(!m.isFinishing()&&!m.isDestroyed())p.f.info("処理結果",log.toString());});
  }
 }
}
