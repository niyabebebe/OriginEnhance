package local.origin.enhance;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.app.UiAutomation;
import android.content.Context;
import android.content.pm.*;
import android.os.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Shell UserService. Fast direct-launch & list-reuse OriginOS automation. */
final class OriginUi {
 static final String PERM="com.vivo.permissionmanager",POWER="com.iqoo.powersaving",SET="com.android.settings";
 static final String HEADER="originui_vtoolbar_normal_title_rom14_0",BAT="バックグラウンド電力コントロール";
 static final String[] RADIO={"all_opt","all_intel","all_vos_button_opt_restrict"};
 static final String[] ALLOW_LABELS={"許可","常に許可","OK","オンにする","有効にする","続行","はい"};
 static final String[] DENY_LABELS={"オフ","禁止","許可しない","拒否"};
 static final String ERR_LOCKED="画面がロックまたは消灯しました";
 final Context c;
 String pkg,label;
 int uid,i;
 long installed;
 UiAutomation ui;
 AccessibilityNodeInfo control;
 boolean opened;
 private Map<String,String> cacheAuto,cachePopup;

 OriginUi(Context context,Parcel p){
  c=context;pkg=p.readString();label=p.readString();uid=p.readInt();installed=p.readLong();i=p.readInt();
 }
 private OriginUi(Context context){c=context;}

 void require(boolean ok){if(!ok)throw new IllegalStateException("対象または設定画面を確認できません");}
 void requireMsg(boolean ok,String msg){if(!ok)throw new IllegalStateException(msg);}
 void awake(){
  requireMsg(c.getSystemService(PowerManager.class).isInteractive()&&!c.getSystemService(KeyguardManager.class).isKeyguardLocked(),ERR_LOCKED);
 }
 void identity(boolean unique)throws Exception{
  awake();
  requireMsg(((Integer)Class.forName("android.app.ActivityManager").getMethod("getCurrentUser").invoke(null))==0,"ユーザー0以外では実行できません");
  PackageManager pm=c.getPackageManager();
  PackageInfo p=pm.getPackageInfo(pkg,0);
  requireMsg(uid>=10000&&uid<100000&&p.applicationInfo.uid==uid&&p.applicationInfo.enabled&&installed>0&&p.firstInstallTime==installed
    &&label.equals(p.applicationInfo.loadLabel(pm).toString()),"対象アプリ情報が一致しません");
  if(unique)for(ApplicationInfo a:pm.getInstalledApplications(0))
   if(!pkg.equals(a.packageName))requireMsg(!label.equals(a.loadLabel(pm).toString()),"同名アプリあり・保留");
 }
 void launch(String... args)throws Exception{
  awake();
  List<String> cmd=new ArrayList<>(Arrays.asList("/system/bin/am","start","--user","0"));
  Collections.addAll(cmd,args);
  ProcessBuilder b=new ProcessBuilder(cmd);
  java.lang.Process p=b.start();
  if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroy();throw new IllegalStateException("画面起動がタイムアウトしました");}
  requireMsg(p.exitValue()==0,"設定画面を起動できません");
  SystemClock.sleep(160);
 }
 void connectUi()throws Exception{
  if(ui!=null)return;
  Class<?> type=Class.forName("android.app.IUiAutomationConnection");
  Object conn=Class.forName("android.app.UiAutomationConnection").getConstructor().newInstance();
  ui=UiAutomation.class.getConstructor(Looper.class,type).newInstance(Looper.getMainLooper(),conn);
  UiAutomation.class.getMethod("connect",int.class).invoke(ui,1);
  AccessibilityServiceInfo info=ui.getServiceInfo();
  info.flags|=AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS|AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
  ui.setServiceInfo(info);
  pageOfApp();
 }
 void disconnectUi(){
  if(ui!=null)try{
   if(opened&&(root(POWER)!=null||root(PERM)!=null||root(SET)!=null))
    launch("--activity-reorder-to-front","-n",Bar.PKG+"/local.origin.enhance.Main");
  }catch(Exception ignored){}finally{
   try{UiAutomation.class.getMethod("disconnect").invoke(ui);}catch(Exception ignored){}
   ui=null;
  }
 }
 AccessibilityNodeInfo root(String owner){
  awake();
  AccessibilityNodeInfo r=ui.getRootInActiveWindow();
  if(r!=null&&owner.contentEquals(r.getPackageName()))return r;
  try{
   List<AccessibilityWindowInfo> wins=ui.getWindows();
   if(wins!=null)for(AccessibilityWindowInfo w:wins){
    if(w==null)continue;
    AccessibilityNodeInfo wr=w.getRoot();
    if(wr!=null&&owner.contentEquals(wr.getPackageName()))return wr;
   }
  }catch(Exception ignored){}
  return null;
 }
 AccessibilityNodeInfo find(AccessibilityNodeInfo r,String id,String text){
  if(r==null)return null;
  AccessibilityNodeInfo hit=findByFullId(r,r.getPackageName()+":id/"+id,text);
  if(hit==null)hit=findByFullId(r,"android:id/"+id,text);
  return hit;
 }
 private AccessibilityNodeInfo findByFullId(AccessibilityNodeInfo r,String fullId,String text){
  AccessibilityNodeInfo hit=null;
  for(AccessibilityNodeInfo n:r.findAccessibilityNodeInfosByViewId(fullId)){
   if(!n.isVisibleToUser()||!r.getPackageName().equals(n.getPackageName())||
      (text!=null&&!text.equals(String.valueOf(n.getText()))))continue;
   requireMsg(hit==null,"同名項目が複数あります");hit=n;
  }
  return hit;
 }
 AccessibilityNodeInfo page(String owner,String id,String title){
  for(int k=0;k<22;k++){
   AccessibilityNodeInfo r=root(owner);
   if(find(r,id,title)!=null)return r;
   // A modal dialog of the same package can be the active window: search every window of the owner.
   try{
    List<AccessibilityWindowInfo> wins=ui.getWindows();
    if(wins!=null)for(AccessibilityWindowInfo w:wins){
     if(w==null)continue;
     AccessibilityNodeInfo wr=w.getRoot();
     if(wr!=null&&owner.contentEquals(wr.getPackageName())&&find(wr,id,title)!=null)return wr;
    }
   }catch(IllegalStateException e){throw e;}catch(Exception ignored){}
   SystemClock.sleep(100);
  }
  StringBuilder dbg=new StringBuilder();
  try{
   List<AccessibilityWindowInfo> wins=ui.getWindows();
   if(wins!=null)for(AccessibilityWindowInfo w:wins){
    AccessibilityNodeInfo wr=w==null?null:w.getRoot();
    dbg.append(wr==null?"null":wr.getPackageName()).append("/t").append(w==null?-1:w.getType()).append(w!=null&&w.isActive()?"*":"").append(' ');
   }
  }catch(Exception e){dbg.append(e.getClass().getSimpleName());}
  throw new IllegalStateException("画面を取得できません ["+owner+" "+id+"="+title+" windows: "+dbg+"]");
 }
 AccessibilityNodeInfo clickableTarget(AccessibilityNodeInfo n){
  AccessibilityNodeInfo cur=n;
  for(int depth=0;depth<4&&cur!=null;depth++){
   if(cur.isVisibleToUser()&&cur.isEnabled()&&cur.isClickable())return cur;
   cur=cur.getParent();
  }
  return n;
 }
 void click(AccessibilityNodeInfo n){
  awake();
  AccessibilityNodeInfo target=clickableTarget(n);
  requireMsg(target!=null&&target.refresh()&&target.isVisibleToUser()&&target.isEnabled()&&target.isClickable()
     &&target.performAction(AccessibilityNodeInfo.ACTION_CLICK),"操作できません");
  SystemClock.sleep(320);
 }
 /** If OriginOS shows a modal dialog (e.g. "[関連付けられた起動] を許可すると..." with 許可 / オフ), select the target option. */
 private boolean acceptChoicePopup(int goal){return acceptChoicePopup(goal,6);}
 private boolean acceptChoicePopup(int goal,int tries){
  awake();
  String[] targets=goal==0?ALLOW_LABELS:DENY_LABELS;
  for(int retry=0;retry<tries;retry++){
   List<AccessibilityNodeInfo> candidates=new ArrayList<>();
   try{
    List<AccessibilityWindowInfo> wins=ui.getWindows();
    if(wins!=null)for(AccessibilityWindowInfo w:wins){
     if(w==null)continue;
     AccessibilityNodeInfo wr=w.getRoot();
     if(wr!=null)candidates.add(wr);
    }
   }catch(Exception ignored){}
   AccessibilityNodeInfo active=ui.getRootInActiveWindow();
   if(active!=null)candidates.add(active);

   for(AccessibilityNodeInfo r:candidates){
    CharSequence pkgName=r.getPackageName();
    if(pkgName==null||Bar.PKG.contentEquals(pkgName)||"com.android.systemui".contentEquals(pkgName))continue;
    boolean hasHeader=find(r,HEADER,label)!=null;
    boolean hasDialogCue=!r.findAccessibilityNodeInfosByText("おすすめします").isEmpty()
     ||!r.findAccessibilityNodeInfosByText("関連付けられた起動").isEmpty()
     ||(!r.findAccessibilityNodeInfosByText("許可").isEmpty()&&!r.findAccessibilityNodeInfosByText("オフ").isEmpty());
    // Skip the underlying detail activity window unless a modal dialog is detected
    if(hasHeader&&!hasDialogCue)continue;
    if(hasDialogCue&&!hasHeader){
     // Standard AlertDialog buttons: button1 = 許可 (positive), button2 = オフ (negative)
     List<AccessibilityNodeInfo> bs=r.findAccessibilityNodeInfosByViewId("android:id/"+(goal==0?"button1":"button2"));
     if(bs!=null)for(AccessibilityNodeInfo b:bs){
      if(b==null||!b.isVisibleToUser()||!b.isEnabled())continue;
      boolean okText=false;
      for(String lbl:targets)if(!b.findAccessibilityNodeInfosByText(lbl).isEmpty())okText=true;
      if(okText&&b.performAction(AccessibilityNodeInfo.ACTION_CLICK)){SystemClock.sleep(320);return true;}
     }
    }
    if(!hasHeader&&!PERM.contentEquals(pkgName)&&!"android".contentEquals(pkgName)&&!POWER.contentEquals(pkgName)&&!hasDialogCue)continue;
    for(String lbl:targets){
     List<AccessibilityNodeInfo> nodes=r.findAccessibilityNodeInfosByText(lbl);
     if(nodes==null)continue;
     for(int idx=nodes.size()-1;idx>=0;idx--){
      AccessibilityNodeInfo n=nodes.get(idx);
      if(n==null||!n.isVisibleToUser()||!n.isEnabled())continue;
      if(!lbl.equals(String.valueOf(n.getText()).trim()))continue;
      AccessibilityNodeInfo parent=n.getParent();
      if(hasHeader&&parent!=null&&(PERM+":id/content").equals(parent.getViewIdResourceName()))continue;
      AccessibilityNodeInfo btn=clickableTarget(n);
      if(btn!=null&&btn.isEnabled()&&btn.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
       SystemClock.sleep(320);
       return true;
      }
     }
    }
   }
   SystemClock.sleep(140);
  }
  return false;
 }
 private AccessibilityNodeInfo findCheckableChild(AccessibilityNodeInfo n){
  if(n==null||!n.isVisibleToUser())return null;
  for(int j=0;j<n.getChildCount();j++){
   AccessibilityNodeInfo ch=n.getChild(j);
   if(ch==null)continue;
   if(ch.isVisibleToUser()&&ch.isCheckable()&&ch.isEnabled())return ch;
   AccessibilityNodeInfo sub=findCheckableChild(ch);
   if(sub!=null)return sub;
  }
  return null;
 }
 AccessibilityNodeInfo scroll(AccessibilityNodeInfo n){
  if(n==null||!n.isVisibleToUser())return null;
  if(n.isScrollable())return n;
  for(int j=0;j<n.getChildCount();j++){
   AccessibilityNodeInfo s=scroll(n.getChild(j));if(s!=null)return s;
  }
  return null;
 }
 AccessibilityNodeInfo row(String owner,String title,String text){
  AccessibilityNodeInfo found=scanRow(owner,title,text,AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,48);
  if(found!=null)return found;
  found=scanRow(owner,title,text,AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD,48);
  if(found!=null)return found;
  throw new IllegalStateException("一覧に項目なし");
 }
 private AccessibilityNodeInfo scanRow(String owner,String title,String text,int dir,int limit){
  for(int j=0;j<limit;j++){
   AccessibilityNodeInfo r=page(owner,HEADER,title);
   AccessibilityNodeInfo n=find(r,"title",text);
   if(n!=null)return n.getParent();
   AccessibilityNodeInfo list=scroll(r);
   // List content is populated after the toolbar title: wait for it instead of giving up.
   if(list==null){if(j<20){SystemClock.sleep(150);continue;}break;}
   if(!list.performAction(dir))break;
   SystemClock.sleep(220);
  }
  return null;
 }
 void pageOfApp(){
  for(int k=0;k<10;k++){
   if(root(Bar.PKG)!=null)return;
   SystemClock.sleep(120);
  }
  throw new IllegalStateException("操作画面が切り替わりました");
 }
 void openDirect(int itemIndex)throws Exception{
  opened=true;
  if(itemIndex==3){
   launch("-a","com.iqoo.powersaving.battery.high.power.jump","-p",POWER);
   page(POWER,HEADER,BAT);
  }else{
   // SoftPermissionDetailActivity contains Auto-start (0), Linked launch (1), and BG popup (2)
   launch("--activity-multiple-task","-a","permission.intent.action.softPermissionDetail","-p",PERM,"--es","packagename",pkg);
   page(PERM,HEADER,label);
  }
 }
 void open()throws Exception{
  openDirect(i);
  if(i==3)click(row(POWER,BAT,label));
 }
 int checked(AccessibilityNodeInfo n){
  if(n==null||!n.isVisibleToUser())return -1;
  int own=n.isCheckable()?(n.isChecked()?0:1):-1;
  if(own!=-1)requireMsg(n.isEnabled(),"項目が無効です");
  // OriginOS keeps the row's own checked flag stale after a toggle; the inner switch is the real one.
  int v=-1;
  for(int j=0;j<n.getChildCount();j++){
   int child=checked(n.getChild(j));
   if(child!=-1){requireMsg(v==-1||child==v,"状態が不一致です");v=child;}
  }
  return v!=-1?v:own;
 }
 private int textState(AccessibilityNodeInfo n){
  if(n==null||!n.isVisibleToUser())return -1;
  CharSequence cs=n.getText();
  if(cs!=null){
   String t=cs.toString().trim();
   if("許可".equals(t)||"常に許可".equals(t))return 0;
   if("オフ".equals(t)||"禁止".equals(t)||"許可しない".equals(t)||"拒否".equals(t))return 1;
  }
  for(int j=0;j<n.getChildCount();j++){
   int c=textState(n.getChild(j));
   if(c!=-1)return c;
  }
  return -1;
 }
 int read(int goal,boolean navigate){
  if(i==3){
   AccessibilityNodeInfo r=page(POWER,"app_name",label);
   requireMsg(find(r,HEADER,BAT)!=null,"電力設定画面を確認できません");
   int result=-1;
   for(int j=0;j<3;j++){
    AccessibilityNodeInfo n=find(r,RADIO[j],null);
    requireMsg(n!=null&&n.isCheckable()&&n.isClickable()&&n.isEnabled(),"選択肢を確認できません");
    if(n.isChecked()){requireMsg(result==-1,"選択状態が異常です");result=j;}
    if(j==goal)control=n;
   }
   return result;
  }
  String header=label;
  String text=i==0?"自動起動":i==1?"連携起動":"バックグラウンドのポップアップ";
  if(navigate)control=row(PERM,header,text);
  else{
   AccessibilityNodeInfo n=find(page(PERM,HEADER,header),"title",text);
   requireMsg(n!=null,"項目を見失いました");control=n.getParent();
  }
  requireMsg(control!=null&&(PERM+":id/content").equals(control.getViewIdResourceName()),"行構造を確認できません");
  int st=checked(control);
  return st!=-1?st:textState(control);
 }
 int provider(boolean fresh){
  Map<String,String> map;
  if(!fresh){
   if(i==0&&cacheAuto!=null)map=cacheAuto;
   else if(i==2&&cachePopup!=null)map=cachePopup;
   else map=OriginState.decode(OriginState.read(c,i==0?"bg_start_up_apps":"start_bg_activity"));
  }else{
   map=OriginState.decode(OriginState.read(c,i==0?"bg_start_up_apps":"start_bg_activity"));
   if(i==0)cacheAuto=map; else if(i==2)cachePopup=map;
  }
  String v=map.get(pkg+"/"+uid);
  return "許可".equals(v)?0:"未許可".equals(v)?1:-1;
 }
 void run(Parcel in,Parcel out)throws Exception{
  int mode=in.readInt(),saved=in.readInt();
  android.os.IBinder storage=in.readStrongBinder();
  require(mode>=0&&mode<=2&&i>=0&&i<4&&storage!=null);
  int[] values={-1,-1,-1,-1};
  try{
   String result=Optimize.run(new Optimize.Target(){
    public int saved(){return saved;}
    public boolean save(int value){
     Parcel data=Parcel.obtain(),reply=Parcel.obtain();
     try{
      data.writeInt(value);
      if(!storage.transact(1,data,reply,0))return false;
      reply.readException();return reply.readInt()==1;
     }catch(Exception e){return false;}
     finally{data.recycle();reply.recycle();}
    }
    public int exchange(int expected,int goal)throws Exception{return OriginUi.this.exchange(expected,goal,false);}
   },i,mode,values);
   out.writeNoException();out.writeInt(values[i]);out.writeString(result);
  }finally{disconnectUi();}
 }
 /** Read after a click: the row and its inner Switch update asynchronously, so retry a transient mismatch. */
 int settled(int goal){
  IllegalStateException last=null;
  for(int k=0;k<12;k++){
   try{return read(goal,false);}
   catch(IllegalStateException e){
    String m=e.getMessage();
    if(m==null||!(m.contains("不一致")||m.startsWith("画面を取得")||m.contains("見失")))throw e;
    last=e;SystemClock.sleep(150);
   }
  }
  throw last;
 }
 /** Close the page and open it again so the switches show stored values. */
 int freshPage(int goal)throws Exception{
  ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
  SystemClock.sleep(350);
  openDirect(i);
  return read(goal,true);
 }
 /** Stored value: provider table when it has the app, otherwise a fresh reopen of the page. */
 int stored(int goal,boolean viaProvider)throws Exception{
  if(viaProvider){
   int pv=provider(true);
   for(int k=0;k<12&&Optimize.valid(i,pv)&&pv!=goal;k++){SystemClock.sleep(250);pv=provider(true);}
   if(Optimize.valid(i,pv))return pv;
  }
  return freshPage(goal);
 }
 /** One real touch at the centre of the inner switch node of the verified target row (found by id, never fixed coordinates). */
 boolean touchSwitch()throws Exception{
  identity(false);
  AccessibilityNodeInfo row=control;
  requireMsg(row!=null&&row.refresh()&&row.isVisibleToUser(),"項目を見失いました");
  AccessibilityNodeInfo sw=findCheckableChild(row);
  if(sw==null||!sw.refresh()||!sw.isVisibleToUser())return false;
  android.graphics.Rect rb=new android.graphics.Rect(),b=new android.graphics.Rect();
  row.getBoundsInScreen(rb);sw.getBoundsInScreen(b);
  if(b.width()<=0||b.height()<=0||!rb.contains(b))return false;
  SystemClock.sleep(500); // let the open animation finish, then re-read the bounds
  requireMsg(sw.refresh()&&sw.isVisibleToUser(),"項目を見失いました");
  sw.getBoundsInScreen(b);
  int x=b.centerX(),y=b.centerY();
  // UiAutomation.injectInputEvent is ignored by this OS page; the shell "input tap" (same uid) works.
  java.lang.Process p=new ProcessBuilder("/system/bin/input","tap",String.valueOf(x),String.valueOf(y)).start();
  boolean ok=p.waitFor(4,TimeUnit.SECONDS)&&p.exitValue()==0;
  if(!ok)p.destroy();
  return ok;
 }
 int exchange(int expected,int goal,boolean screenReady)throws Exception{
  require(OriginState.tested()&&android.os.Process.myUid()==2000&&pkg.matches("[a-zA-Z0-9_.]+")&&!label.trim().isEmpty()
    &&i>=0&&i<4&&((expected==-1&&goal==-1)||(Optimize.valid(i,expected)&&Optimize.valid(i,goal)&&expected!=goal)));
  boolean dual=i==0||i==2;
  boolean needUnique=i==3;
  identity(false);
  if(dual&&expected==-1&&!screenReady){
   int pv=provider(false);
   if(Optimize.valid(i,pv))return pv;
  }
  if(!screenReady&&!opened){
   identity(needUnique);
   connectUi();
   open();
  }
  int value=read(goal,expected==-1||dual);
  if(expected==-1||value!=expected)return expected==-1?value:-1;
  identity(needUnique);
  requireMsg(read(goal,false)==expected,"変更前の値を確認できません");
  int after;
  if(i==3){
   click(control);
   after=settled(goal);
   for(int k=0;k<4&&after!=goal;k++){SystemClock.sleep(100);after=settled(goal);}
  }else{
   // OriginOS rows ignore ACTION_CLICK on the row itself: click the inner switch, then its containers.
   // Auto-start and popup rows never commit this way, so they go straight to the verified touch below.
   after=expected;
   if(!dual){
    AccessibilityNodeInfo inner=findCheckableChild(control);
    AccessibilityNodeInfo[] chain={inner,control.getParent()};
    for(int c=0;c<chain.length&&after!=goal;c++){
     AccessibilityNodeInfo node=chain[c];
     if(node==null||!node.refresh()||!node.isEnabled())continue;
     boolean did=node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
     SystemClock.sleep(280);
     if(goal==0)acceptChoicePopup(goal,did?6:1);
     after=settled(goal);
     for(int k=0;k<3&&after!=goal;k++){SystemClock.sleep(120);after=settled(goal);}
    }
   }
   // The on-screen switch can change without being committed: read the stored value back,
   // and only if it differs reopen the page fresh and send one real touch to the inner switch.
   int real=dual?-1:stored(goal,false);
   if(real!=goal){
    if(i==2||dual)freshPage(goal);
    require(touchSwitch());
    SystemClock.sleep(300);
    if(goal==0&&i!=2)acceptChoicePopup(goal,6);
    real=stored(goal,dual);
   }
   after=real;
  }
  return after;
 }

 private static String errMsg(Exception e){
  String m=e.getMessage();
  return (m!=null&&!m.isEmpty())?m:"取得・操作不可";
 }

 /** High-speed batch execution: combines Auto-start, Linked launch & BG popup in 1 SoftPermissionDetailActivity per app, and reuses BackgroundHighUsageActivity for battery. */
 static void runBatch(Context c,Parcel in,Parcel out)throws Exception{
  int mode=in.readInt(),maskBits=in.readInt();
  android.os.IBinder storage=in.readStrongBinder();
  int count=in.readInt();
  OriginUi op=new OriginUi(c);
  op.require(OriginState.tested()&&android.os.Process.myUid()==2000&&mode>=0&&mode<=2&&storage!=null&&count>=0&&count<=200);
  String[] pkgs=new String[count],labels=new String[count];
  int[] uids=new int[count];
  long[] installs=new long[count];
  int[][] saved=new int[count][4];
  int[][] values=new int[count][4];
  String[][] results=new String[count][4];
  for(int a=0;a<count;a++){
   pkgs[a]=in.readString();labels[a]=in.readString();uids[a]=in.readInt();installs[a]=in.readLong();
   for(int j=0;j<4;j++){saved[a][j]=in.readInt();values[a][j]=-1;}
  }
  boolean[] mask=new boolean[4];
  for(int j=0;j<4;j++)mask[j]=(maskBits&(1<<j))!=0;

  if(mask[0])op.cacheAuto=OriginState.decode(OriginState.read(c,"bg_start_up_apps"));
  if(mask[2])op.cachePopup=OriginState.decode(OriginState.read(c,"start_bg_activity"));

  try{
   // Phase 1: Auto-start (0), Linked launch (1), BG popup (2) — 1 SoftPermissionDetailActivity open per app
   if(mask[0]||mask[1]||mask[2]){
    for(int a=0;a<count;a++){
     op.awake();
     boolean[] need={mask[0],mask[1],mask[2]};
     for(int j=0;j<3;j++){
      if(!need[j])continue;
      if(mode==Optimize.RESTORE&&saved[a][j]==-1){results[a][j]="復元記録なし";need[j]=false;continue;}
      if(j==0||j==2){
       op.bind(pkgs[a],labels[a],uids[a],installs[a],j);
       if(canFinishWithoutUi(op,mode,saved[a][j])){
        try{results[a][j]=execOne(op,storage,a,j,mode,saved[a][j],values[a],false);}
        catch(IllegalStateException e){if(ERR_LOCKED.equals(e.getMessage()))throw e;results[a][j]=errMsg(e);}
        need[j]=false;
       }
      }
     }
     if(!need[0]&&!need[1]&&!need[2])continue;
     boolean openedDetail=false;
     try{
      op.bind(pkgs[a],labels[a],uids[a],installs[a],0);
      op.identity(false);
      op.connectUi();
      op.openDirect(0); // Opens SoftPermissionDetailActivity for this package
      openedDetail=true;
      for(int j=0;j<3;j++){
       if(!need[j])continue;
       op.i=j;op.control=null;
       try{results[a][j]=execOne(op,storage,a,j,mode,saved[a][j],values[a],true);}
       catch(IllegalStateException e){if(ERR_LOCKED.equals(e.getMessage()))throw e;results[a][j]=errMsg(e);}
      }
     }catch(IllegalStateException e){
      if(ERR_LOCKED.equals(e.getMessage()))throw e;
      for(int j=0;j<3;j++)if(need[j]&&results[a][j]==null)results[a][j]=errMsg(e);
     }finally{
      if(openedDetail&&op.ui!=null){
       op.ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
       SystemClock.sleep(180);
      }
     }
    }
   }

   // Phase 2: Battery control (3) — reuse BackgroundHighUsageActivity list
   if(mask[3]){
    boolean listOpen=false;
    for(int a=0;a<count;a++){
     op.awake();
     if(mode==Optimize.RESTORE&&saved[a][3]==-1){results[a][3]="復元記録なし";continue;}
     op.bind(pkgs[a],labels[a],uids[a],installs[a],3);
     boolean enteredDetail=false;
     try{
      op.identity(true);
      op.connectUi();
      if(!listOpen||op.root(POWER)==null){op.openDirect(3);listOpen=true;}
      else op.page(POWER,HEADER,BAT);
      op.click(op.row(POWER,BAT,labels[a]));
      enteredDetail=true;
      results[a][3]=execOne(op,storage,a,3,mode,saved[a][3],values[a],true);
     }catch(IllegalStateException e){
      if(ERR_LOCKED.equals(e.getMessage()))throw e;
      results[a][3]=errMsg(e);
     }finally{
      if(enteredDetail&&op.ui!=null){
       op.ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
       SystemClock.sleep(220);
      }
     }
    }
   }
  }finally{
   op.disconnectUi();
  }

  out.writeNoException();
  out.writeInt(count);
  for(int a=0;a<count;a++){
   for(int j=0;j<4;j++)out.writeInt(values[a][j]);
   for(int j=0;j<4;j++)out.writeString(results[a][j]);
  }
 }

 private void bind(String p,String l,int u,long inst,int item){
  pkg=p;label=l;uid=u;installed=inst;i=item;control=null;
 }

 /** Only skip UI when provider has a valid known value AND no change is needed. */
 private static boolean canFinishWithoutUi(OriginUi op,int mode,int saved){
  if(mode==Optimize.RESTORE&&saved==-1)return true;
  if(saved!=-1&&!Optimize.valid(op.i,saved))return true;
  int now=op.provider(false);
  if(!Optimize.valid(op.i,now))return false; // If missing from provider, open SoftPermissionDetailActivity to check UI!
  if(mode==Optimize.CHECK)return true;
  if(mode==Optimize.APPLY&&(now==0||(saved!=-1&&saved!=now)))return true;
  if(mode==Optimize.RESTORE&&(now==saved||now!=0))return true;
  return false;
 }

 private static String execOne(OriginUi op,android.os.IBinder storage,int appIndex,int itemIndex,int mode,int savedVal,int[] outValues,boolean screenReady)throws Exception{
  return Optimize.run(new Optimize.Target(){
   public int saved(){return savedVal;}
   public boolean save(int value){
    Parcel data=Parcel.obtain(),reply=Parcel.obtain();
    try{
     data.writeInt(appIndex);data.writeInt(itemIndex);data.writeInt(value);
     if(!storage.transact(2,data,reply,0))return false;
     reply.readException();return reply.readInt()==1;
    }catch(Exception e){return false;}
    finally{data.recycle();reply.recycle();}
   }
   public int exchange(int expected,int goal)throws Exception{
    return op.exchange(expected,goal,screenReady);
   }
  },itemIndex,mode,outValues);
 }
}
