package local.origin.enhance;

public final class FeatureTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  for(int k:new int[]{115,114}){
   int slot=k==115?0:2;
   for(int d:new int[]{649,650,1500}){
    VolumeGate g=new VolumeGate();
    check(g.event(k,1,0)==-1);
    check(g.event(k,2,500)==-1);
    check(g.event(k,0,d)==-1);
    check(g.event(k,0,d+1)==-1);
   }
   for(int gap:new int[]{100,300,301}){
    VolumeGate g=new VolumeGate();
    check(!g.second(k,0)&&g.event(k,1,0)==-1&&g.event(k,0,260)==-1);
    check(g.second(k,260+gap)==(gap<=300)&&!g.second(229-k,260+gap));
    check(g.event(k,1,260+gap)==-1);
    check(g.event(k,0,360+gap)==(gap>300?-1:slot+1));
   }
   for(int other:new int[]{116,229-k})for(int first:new int[]{other,k}){
    int second=k+other-first;
    VolumeGate g=new VolumeGate();
    check(g.event(first,1,0)==-1&&g.event(second,1,30)==-1);
    check(g.event(first,0,750)==-1&&g.event(second,0,850)==-1);
   }
  }
  check(PermissionValue.describe(null).equals("取得不可"));
  check(PermissionValue.describe("2").equals("取得不可"));
  check(PermissionValue.describe("1").equals("未許可"));
  String[] states={PermissionValue.describe("0"),"許可","許可","制限なし相当"};
  check(PermissionValue.summary(states).equals("最適化済み"));
  for(int i=0;i<4;i++){
   String old=states[i];
   states[i]="取得不可";check(PermissionValue.summary(states).equals("判定不可"));
   states[i]="未許可";check(PermissionValue.summary(states).equals("未設定あり"));
   states[i]=old;
  }
  check(StockRisk.level("com.android.systemui")==3);
  check(StockRisk.level("com.vivo.agent")==2);
  check(StockRisk.level("com.example.unverified")==4);
  for(String power:new String[]{"制限あり（スマート）","制限あり（制限）"})
   check(PermissionValue.summary(new String[]{"許可","許可","許可",power}).equals("未設定あり"));
  System.out.println("FeatureTest passed");
 }
}
