package local.origin.enhance;

/** 0 = allowed, 1 = denied / smart, 2 = restricted. */
final class Optimize {
 static final int CHECK=0, APPLY=1, RESTORE=2;
 interface Target {
  int saved();
  boolean save(int value);
  int exchange(int expected,int desired) throws Exception;
 }
 static boolean valid(int i,int value){return i>=0&&i<4&&value>=0&&value<=(i==3?2:1);}
 static String describe(int i,int v){
  if(!valid(i,v))return "取得不可";
  if(i!=3)return v==0?"許可":"未許可";
  return v==0?"制限なし相当":v==1?"制限あり（スマート）":"制限あり（制限）";
 }
 static String run(Target t,int i,int mode,int[] state)throws Exception{
  int old=t.saved();
  if(mode==RESTORE&&old==-1)return "復元記録なし";
  if(old!=-1&&!valid(i,old))return "記録異常";
  int now=state[i]=t.exchange(-1,-1);
  if(!valid(i,now))return "取得不可・変更なし";
  if(mode==CHECK)return describe(i,now);
  if(mode==APPLY){
   if(now==0)return "既に許可";
   if(old!=-1&&old!=now)return "手動変更あり・保留";
   if(!t.save(now))return "保存失敗・変更なし";
  }else if(mode==RESTORE){
   if(now==old)return t.save(-1)?"元の値を確認":"記録消去失敗";
   if(now!=0)return "手動変更あり・保留";
  }else throw new IllegalArgumentException();
  int goal=mode==APPLY?0:old;
  state[i]=-1;
  int after=state[i]=t.exchange(now,goal);
  if(after!=goal)return "反映を確認できません（OS が自動操作を受け付けない可能性）・復元記録保持";
  if(mode==RESTORE&&!t.save(-1))return "復元済み・記録消去失敗";
  return mode==RESTORE?"復元済み":"適用済み";
 }
}
