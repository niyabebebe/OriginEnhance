package local.origin.enhance;

// Return 1 (up twice) or 3 (down twice) on release only. Holding is never a gesture.
final class VolumeGate {
 int held,last;
 long down,up;
 boolean blocked;
 boolean second(int key,long now){return held==0&&last==(key==115?1:2)&&now>=up&&now-up<=300;}
 int event(int key,int value,long now){
  if(value!=0&&value!=1)return -1;
  int bit=key==116?4:key==115?1:2;
  if(value==1){
   if(held!=0||bit==4){blocked=true;last=0;}
   held|=bit;down=now;
   return -1;
  }
  if((held&bit)==0)return -1;
  held&=~bit;
  if(blocked){blocked=held!=0;return -1;}
  long d=now-down;
  int base=bit==1?0:2;
  if(d<0||d>260){last=0;return -1;}
  if(last==bit&&down>=up&&down-up<=300){last=0;return base+1;}
  last=bit;up=now;return -1;
 }
}
