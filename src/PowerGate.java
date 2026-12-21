package local.origin.enhance;

/** One scheduled request per eligible press. No synthetic power events, no input grabs. */
final class PowerGate {
 private boolean claimed;
 private long down=-1,last=-10000;
 private boolean eligible,upVol,downVol;
 private int sequence;
 int threshold=530;
 int event(int key,int value,long now,boolean awake){
  if(value==2)return 0;
  if(key==114||key==115){
   if(key==114)downVol=value!=0;else upVol=value!=0;
   cancel();last=now;return 0;
  }
  if(key!=116)return 0;

  if(value==1){
   ++sequence;claimed=false;
   eligible=down<0&&awake&&!upVol&&!downVol&&now-last>=3000;
   down=last=now;return held();
  }
  long duration=now-down;
  boolean ok=value==0&&down>=0&&eligible&&awake&&duration>=threshold;
  last=now;down=-1;eligible=false;
  if(!ok)cancel();
  return 0;
 }
 int held(){return eligible&&down>=0?sequence:0;}
 boolean claim(int id){if(claimed||!valid(id))return false;claimed=true;return true;}
 void cancel(){eligible=false;++sequence;}
 boolean valid(int id){return id!=0&&sequence==id&&!upVol&&!downVol;}
}
