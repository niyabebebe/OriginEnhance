package local.origin.enhance;
public class OptimizeTest {
 static class Fake implements Optimize.Target {
  int old=-1,value,writes;boolean fail,interrupt,race;
  public int saved(){return old;}
  public boolean save(int v){if(fail)return false;old=v;return true;}
  public int exchange(int expected,int desired){
   if(expected<0)return value;
   if(race)value=2;
   if(expected!=value)return -1;
   if(old<0)throw new AssertionError();
   writes++;value=desired;
   if(interrupt)throw new IllegalStateException();
   return value;
  }
 }
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  int[] s=new int[4];
  for(int mask=0;mask<16;mask++){
   Fake[][] apps=new Fake[3][4];
   for(int a=0;a<3;a++)for(int i=0;i<4;i++){
    Fake f=apps[a][i]=new Fake();int before=f.value=i==3?a:a%2;
    Optimize.run(f,i,0,s);ok(f.writes==0&&s[i]==before);
    if((mask&(1<<i))==0)continue;
    Optimize.run(f,i,1,s);Optimize.run(f,i,1,s);
    ok(f.value==0&&f.old==(before==0?-1:before)&&f.writes==(before==0?0:1));
   }
   for(int a=0;a<3;a++)for(int i=0;i<4;i++){
    Fake f=apps[a][i];Optimize.run(f,i,2,s);
    ok(f.value==(i==3?a:a%2)&&f.old==-1);
   }
  }
  Fake f=new Fake();f.value=-1;Optimize.run(f,1,1,s);ok(f.writes==0);
  f.fail=true;f.value=1;Optimize.run(f,2,1,s);ok(f.writes==0);
  f.fail=false;f.interrupt=true;
  try{Optimize.run(f,3,1,s);throw new AssertionError();}catch(IllegalStateException expected){}
  ok(f.old==1&&f.value==0&&s[3]==-1);
  f.interrupt=false;f.value=2;Optimize.run(f,3,2,s);ok(f.value==2&&f.old==1);
  f.value=0;Optimize.run(f,3,2,s);ok(f.value==1&&f.old==-1);
  f.race=true;Optimize.run(f,3,1,s);ok(f.value==2&&f.old==1);
  System.out.println("PASS 16 masks, 3 apps, replay, restore, unknown, failed save, interruption, manual change, race");
 }
}
