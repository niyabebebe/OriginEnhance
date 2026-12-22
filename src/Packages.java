package local.origin.enhance;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Packages extends BaseAdapter {
 final Features f;
 final Main m;
 final UiKit ui;
 final boolean stock;
 final List<Item> items=new ArrayList<>(),visible=new ArrayList<>();
 final Set<String> selected=new LinkedHashSet<>();
 TextView count;
 Button batchBtn;
 EditText search;
 CheckBox system;
 int category=-1;
 AlertDialog dialog;
 static final String[] names={"自動起動","連携起動","バックグラウンドのポップアップ","バッテリー管理"};
 static final String[] shortNames={"自動","連携","ポップ","電力"};

 static final class Item {
  final ApplicationInfo app;
  final String[] state={"取得不可","取得不可","取得不可","取得不可"};
  final String id,label,status;
  final boolean system,installed;
  Item(ApplicationInfo a,PackageManager pm){
   app=a;id=a.packageName;
   installed=(a.flags&ApplicationInfo.FLAG_INSTALLED)!=0;
   system=(a.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
   String s=id;
   try{s=a.loadLabel(pm).toString();}catch(RuntimeException ignored){}
   label=s;
   status=(!installed?"未インストール":a.enabled?"有効":"無効")+"  "+
    ((a.flags&ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0?"更新済みシステム":system?"システム":"ユーザー");
  }
 }

 Packages(Features host,boolean inventory){f=host;m=f.m;ui=m.uiKit;stock=inventory;}

 void show(){
  LinearLayout l=new LinearLayout(m);
  l.setOrientation(LinearLayout.VERTICAL);
  l.setBackgroundColor(ui.bg);
  l.setPadding(ui.dp(12),ui.dp(10),ui.dp(12),ui.dp(10));

  search=ui.searchBox(l,"アプリ名・パッケージ名で絞り込み");

  if(!stock){
   LinearLayout controls=new LinearLayout(m);
   controls.setOrientation(LinearLayout.HORIZONTAL);
   controls.setGravity(Gravity.CENTER_VERTICAL);
   LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);
   clp.topMargin=ui.dp(8);
   system=new CheckBox(m);system.setText("システムも表示");system.setTextSize(13);system.setTextColor(ui.ink);
   system.setOnCheckedChangeListener((v,b)->filter());
   controls.addView(system,new LinearLayout.LayoutParams(0,-2,1f));
   ui.compactButton(controls,"表示分を選択",false,0,v->{for(Item a:visible)selected.add(a.id);filter();});
   View sp=new View(m);controls.addView(sp,new LinearLayout.LayoutParams(ui.dp(6),1));
   ui.compactButton(controls,"全解除",false,0,v->{selected.clear();filter();});
   l.addView(controls,clp);
  }
  if(stock){
   Spinner risk=new Spinner(m);
   ArrayList<String> labels=new ArrayList<>();labels.add("全分類");Collections.addAll(labels,StockRisk.LABEL);
   risk.setAdapter(new ArrayAdapter<String>(m,android.R.layout.simple_spinner_dropdown_item,labels));
   risk.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
    public void onNothingSelected(AdapterView<?> a){}
    public void onItemSelected(AdapterView<?> a,View v,int index,long id){category=index-1;if(count!=null)filter();}
   });
   LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);rlp.topMargin=ui.dp(6);
   l.addView(risk,rlp);
  }

  count=ui.text(l,"読み込み中…",12,ui.sub,false,6);
  ListView list=new ListView(m);
  list.setDivider(null);
  list.setDividerHeight(ui.dp(6));
  list.setAdapter(this);
  LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,0,1f);
  llp.topMargin=ui.dp(6);
  l.addView(list,llp);
  list.setOnItemClickListener((p,v,i,id)->details(visible.get(i)));

  if(!stock){
   LinearLayout footer=new LinearLayout(m);
   footer.setOrientation(LinearLayout.HORIZONTAL);
   footer.setGravity(Gravity.CENTER_VERTICAL);
   footer.setPadding(ui.dp(10),ui.dp(8),ui.dp(10),ui.dp(8));
   footer.setBackground(ui.stroke(ui.card,ui.divider,16));
   LinearLayout.LayoutParams flp=new LinearLayout.LayoutParams(-1,-2);
   flp.topMargin=ui.dp(8);
   batchBtn=ui.compactButton(footer,"一括設定・最適化へ進む (0件)",true,1f,v->review());
   l.addView(footer,flp);
  }

  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){filter();}
   public void afterTextChanged(Editable e){}
  });

  AlertDialog.Builder b=new AlertDialog.Builder(m)
   .setTitle(stock?"プリインストール（読み取り専用）":"通知とバッテリー")
   .setView(l).setNegativeButton("閉じる",null);
  dialog=ui.showSheet(b,true);

  new Thread(()->{
   List<Item> data=new ArrayList<>();
   try{
    for(ApplicationInfo a:f.pm.getInstalledApplications(stock?PackageManager.MATCH_UNINSTALLED_PACKAGES:0)){
     Item x=new Item(a,f.pm);
     if(stock?x.system:x.installed)data.add(x);
    }
    if(!stock){
     String[] raw=m.originStates();
     Map<String,String> auto=OriginState.decode(raw[0]),popup=OriginState.decode(raw[1]);
     for(Item x:data){
      String k=x.id+"/"+x.app.uid;
      if(auto.containsKey(k))x.state[0]=auto.get(k);
      if(popup.containsKey(k))x.state[2]=popup.get(k);
     }
    }
    Collections.sort(data,(x,y)->x.label.compareToIgnoreCase(y.label));
    m.runOnUiThread(()->{if(dialog.isShowing()){items.addAll(data);filter();if(data.size()<2)f.askAppList();}});
   }catch(RuntimeException e){m.runOnUiThread(()->count.setText("取得不可"));}
  }).start();
 }

 void filter(){
  String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  visible.clear();
  int[] totals=new int[StockRisk.LABEL.length];
  for(Item a:items)if((stock||system.isChecked()||!a.system)&&(a.id+" "+a.label).toLowerCase(Locale.ROOT).contains(q)){
   int risk=StockRisk.level(a.id);totals[risk]++;
   if(category<0||category==risk)visible.add(a);
  }
  String result="表示 "+visible.size()+" / "+items.size()+" 件";
  if(stock)for(int i=0;i<totals.length;i++)result+="  • "+StockRisk.LABEL[i]+" "+totals[i];
  else{
   result+="  • 選択中 "+selected.size()+" 件";
   if(batchBtn!=null)batchBtn.setText("一括設定・最適化へ進む ("+selected.size()+"件)");
  }
  count.setText(result);
  notifyDataSetChanged();
 }

 public int getCount(){return visible.size();}
 public Item getItem(int i){return visible.get(i);}
 public long getItemId(int i){return i;}

 private int toneFor(String st){
  if("許可".equals(st)||"制限なし相当".equals(st))return 1;
  if("未許可".equals(st)||"制限あり（スマート）".equals(st))return 2;
  if("制限あり（制限）".equals(st))return 3;
  return 0;
 }

 public View getView(int i,View old,ViewGroup parent){
  Item a=getItem(i);
  LinearLayout card=new LinearLayout(m);
  card.setOrientation(LinearLayout.HORIZONTAL);
  card.setGravity(Gravity.CENTER_VERTICAL);
  card.setPadding(ui.dp(10),ui.dp(10),ui.dp(10),ui.dp(10));
  boolean isSel=!stock&&selected.contains(a.id);
  card.setBackground(ui.stroke(isSel?ui.tint:ui.card,isSel?ui.accent:ui.divider,14));

  if(!stock){
   CheckBox c=new CheckBox(m);c.setChecked(isSel);c.setFocusable(false);c.setContentDescription(a.label);
   c.setOnCheckedChangeListener((v,b)->{if(b)selected.add(a.id);else selected.remove(a.id);filter();});
   card.addView(c);
  }
  ImageView icon=new ImageView(m);
  try{icon.setImageDrawable(a.app.loadIcon(f.pm));}catch(RuntimeException ignored){}
  LinearLayout.LayoutParams ilp=new LinearLayout.LayoutParams(ui.dp(36),ui.dp(36));
  ilp.rightMargin=ui.dp(10);
  card.addView(icon,ilp);

  LinearLayout mid=new LinearLayout(m);mid.setOrientation(LinearLayout.VERTICAL);
  TextView title=new TextView(m);title.setText(a.label);title.setTextSize(14);title.setTextColor(ui.ink);
  title.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);
  mid.addView(title);

  TextView pkg=new TextView(m);pkg.setText(a.id);pkg.setTextSize(11);pkg.setTextColor(ui.sub);
  pkg.setSingleLine(true);pkg.setEllipsize(TextUtils.TruncateAt.END);
  mid.addView(pkg);

  if(stock){
   TextView st=new TextView(m);st.setText(a.status+" • "+StockRisk.LABEL[StockRisk.level(a.id)]);
   st.setTextSize(11);st.setTextColor(ui.sub);
   mid.addView(st);
  }else{
   LinearLayout badges=new LinearLayout(m);badges.setOrientation(LinearLayout.HORIZONTAL);
   LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,-2);blp.topMargin=ui.dp(5);
   for(int j=0;j<4;j++){
    TextView p=ui.statusPill(shortNames[j],toneFor(a.state[j]));
    p.setTextSize(10);
    p.setPadding(ui.dp(6),ui.dp(2),ui.dp(6),ui.dp(2));
    LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(-2,-2);
    if(j>0)plp.leftMargin=ui.dp(4);
    badges.addView(p,plp);
   }
   mid.addView(badges,blp);
  }

  card.addView(mid,new LinearLayout.LayoutParams(0,-2,1f));
  card.setOnClickListener(v->details(a));
  return card;
 }

 void details(Item a){
  String body=a.id+"\n"+a.status+"\n";
  if(stock)body+="場所  "+a.app.sourceDir+"\n分類  "+StockRisk.LABEL[StockRisk.level(a.id)]+"\nOSや関連機能に影響する可能性があり、安全に削除できることを確認した項目はありません。";
  else{
   for(int i=0;i<names.length;i++)body+="\n"+names[i]+"："+a.state[i];
   body+="\n履歴ロック（任意）：取得不可\n\n履歴画面のカードメニューから鍵マークでロックできます。";
   try{
    if(f.pm.getPackageInfo(a.id,0).applicationInfo.targetSdkVersion>0)
     body+="\n通知権限："+(f.pm.checkPermission("android.permission.POST_NOTIFICATIONS",a.id)==0?"許可":"未許可");
   }catch(Exception ignored){}
  }
  AlertDialog.Builder b=new AlertDialog.Builder(m).setTitle(a.label).setMessage(body).setNegativeButton("閉じる",null);
  if(a.installed)b.setPositiveButton("アプリ情報",(d,w)->open(a.id));
  b.show();
 }
 void open(String id){
  try{m.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+id)));}
  catch(RuntimeException e){f.info("取得不可","アプリ情報を開けません。");}
 }
 void settings(Intent i){
  try{m.startActivity(i);}catch(RuntimeException e){f.info("取得不可","本体設定から開いてください。");}
 }

 void review(){
  if(selected.isEmpty()){f.info("対象なし","通知を優先したいアプリを選択してください。");return;}
  LinearLayout l=new LinearLayout(m);
  l.setOrientation(LinearLayout.VERTICAL);
  l.setBackgroundColor(ui.bg);
  l.setPadding(ui.dp(14),ui.dp(12),ui.dp(14),ui.dp(16));

  ui.section(l,"1. 対象項目を選択（"+selected.size()+" アプリ選択中）",0);
  LinearLayout optCard=ui.card(l,0);
  CheckBox[] options=new CheckBox[names.length];
  for(int i=0;i<names.length;i++)options[i]=ui.check(optCard,names[i],true);

  ui.section(l,"2. 高速一括操作（純正一覧を使い回し）",12);
  LinearLayout actCard=ui.card(l,0);
  ui.text(actCard,"変更前の値は端末内に自動保存され、いつでも元に戻せます。電池消費が増える場合があり、通知到達は保証されません。",12,ui.sub,false,0);
  ui.button(actCard,"一括最適化を実行",true,10,v->NotifyBatch.start(this,options,Optimize.APPLY));
  LinearLayout row2=new LinearLayout(m);row2.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout.LayoutParams r2lp=new LinearLayout.LayoutParams(-1,-2);r2lp.topMargin=ui.dp(8);
  ui.compactButton(row2,"状態を再取得",false,1f,v->NotifyBatch.start(this,options,Optimize.CHECK));
  View sp=new View(m);row2.addView(sp,new LinearLayout.LayoutParams(ui.dp(8),1));
  ui.compactButton(row2,"選択分を復元",false,1f,v->NotifyBatch.start(this,options,Optimize.RESTORE));
  actCard.addView(row2,r2lp);

  ui.section(l,"3. 手動確認・純正設定ショートカット",12);
  LinearLayout manCard=ui.card(l,0);
  ui.row(manCard,"🚀",ui.elevated,ui.ink,"自動起動の一覧を開く","BgStartUpManagerActivity",null,0,
   v->settings(new Intent("com.iqoo.secure.BGSTARTUPMANAGER").setPackage("com.vivo.permissionmanager")));
  ui.divider(manCard);
  ui.row(manCard,"🔋",ui.elevated,ui.ink,"バックグラウンド電力一覧を開く","BackgroundHighUsageActivity",null,0,
   v->settings(new Intent("com.iqoo.powersaving.battery.high.power.jump").setPackage("com.iqoo.powersaving")));
  ui.divider(manCard);
  ui.row(manCard,"📌",ui.elevated,ui.ink,"手動比較用に現在値を保存","自動起動・ポップアップのスナップショット",null,0,v->snapshot(options));
  ui.divider(manCard);
  ui.row(manCard,"🔍",ui.elevated,ui.ink,"以前の値と比較・手動で復元","保存済みのスナップショットを確認",null,0,v->compare());

  ui.showSheet(new AlertDialog.Builder(m).setTitle("一括設定・最適化").setView(ui.scroll(l)).setNegativeButton("閉じる",null),false);
 }

 String prefix(Item x){
  return "origin/"+android.os.Build.DISPLAY+"/"+x.id+"/"+x.app.uid+"/";
 }
 void snapshot(CheckBox[] options){
  SharedPreferences.Editor edit=f.prefs.edit();
  int n=0;
  for(Item x:items)if(selected.contains(x.id)){
   for(int i=0;i<names.length;i++){
    String k=prefix(x)+i;
    if(!options[i].isChecked()||f.prefs.contains(k)||"取得不可".equals(x.state[i]))continue;
    edit.putString(k,x.state[i]).putLong(k+"/date",System.currentTimeMillis());n++;
   }
  }
  if(n>0)edit.apply();
  f.info("変更前の記録",n+" 項目を追加しました。取得不可と保存済みの項目はスキップしました。");
 }
 void compare(){
  LinearLayout l=f.column();
  ui.text(l,"保存時 → 一覧取得時。記録は同じOSビルド・アプリID・UIDでのみ表示します。",12,ui.sub,false,0);
  int n=0;
  for(Item x:items)if(selected.contains(x.id)){
   String s="";
   for(int i=0;i<names.length;i++){
    String k=prefix(x)+i;
    if(f.prefs.contains(k))s+="\n"+names[i]+"  "+f.prefs.getString(k,"")+" → "+x.state[i]+"\n"+new Date(f.prefs.getLong(k+"/date",0));
   }
   if(s.isEmpty())continue;
   n++;
   LinearLayout c=ui.card(l,10);
   ui.text(c,x.label+" ("+x.id+")"+s,13,ui.ink,false,0);
   ui.button(c,"アプリ情報を開く",false,8,v->open(x.id));
   ui.button(c,"このアプリの記録を破棄",false,6,v->new AlertDialog.Builder(m).setTitle(x.id).setMessage("保存した値を削除します。端末設定は変更されません。").setNegativeButton("戻る",null).setPositiveButton("破棄",(d,w)->{
    SharedPreferences.Editor edit=f.prefs.edit();
    for(int i=0;i<names.length;i++)edit.remove(prefix(x)+i).remove(prefix(x)+i+"/date");
    edit.apply();v.setEnabled(false);
   }).show());
  }
  if(n==0){f.info("記録なし","選択したアプリの記録はありません。");return;}
  ui.showSheet(new AlertDialog.Builder(m).setTitle("手動復元用の記録").setView(ui.scroll(l)).setNegativeButton("閉じる",null),false);
 }
}
