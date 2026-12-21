package local.origin.enhance;
public class GateTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  int count=0;
  for(int ms=1;ms<=4000;ms++){
   PowerGate g=new PowerGate();
   int token=g.event(116,1,10000,true);
   check(g.event(116,2,10001,true)==0);
   if(ms>530)check(g.claim(token));
   g.event(116,0,10000+ms,true);
   check(g.claim(token)==(ms==530));
   check(!g.claim(token));
   check(g.event(116,0,10001+ms,true)==0);
   count++;
  }
  PowerGate g=new PowerGate();
  check(g.event(116,1,10000,false)==0);check(g.event(116,0,10800,true)==0);
  int t=g.event(116,1,15000,true);g.event(116,0,15800,false);check(!g.claim(t));
  for(int k:new int[]{114,115,116}){
   g=new PowerGate();t=g.event(116,1,10000,true);g.event(k,1,10300,true);check(!g.claim(t));
   g=new PowerGate();int id=g.event(116,1,10000,true);g.event(116,0,10900,true);g.event(k,1,11000,true);check(!g.valid(id));
  }
  g=new PowerGate();
  for(int i=0;i<10;i++){check((g.event(116,1,10000+250*i,true)!=0)==(i==0));check(g.event(116,0,10110+250*i,true)==0);}
  g=new PowerGate();g.threshold=900;t=g.event(116,1,10000,true);g.event(116,0,10899,true);check(!g.claim(t));
  System.out.println("PASS "+count+" durations, repeats, volume chords, lock, threshold, rapid presses");
 }
}
