package local.origin.enhance;

import android.app.*;
import android.content.*;
import android.os.*;

/** Sample cards used to check the island display. */
final class IslandControl {
 /** Shows a sample card for 20 seconds. */
 static void sample(Context ctx,int kind){
  Context c=ctx.getApplicationContext();
  int id=0x3000+kind;
  if(ctx instanceof Activity)((Activity)ctx).moveTaskToBack(true); // the island is hidden while its own app is in front
  if(kind==3){Island.post(c,id,CodeCopy.card(c,id,"482913","Origin Enhance",Island.appIcon(c,c.getPackageName())));}
  else Island.post(c,id,sampleCard(c,kind,id));
  new Handler(Looper.getMainLooper()).postDelayed(()->Island.end(c,id,kind==Island.CALL?Island.SCENE_CALL:Island.SCENE_GENERIC),20000);
 }

 private static Island.Card sampleCard(Context c,int kind,int id){
  Island.Card k=new Island.Card();
  k.kind=kind;k.app="Origin Enhance";k.icon=Island.appIcon(c,c.getPackageName());
  k.click=PendingIntent.getActivity(c,id,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  if(kind==Island.CALL){
   k.title="テスト通話";k.text="着信中（テスト）";
   k.buttons.add(new Island.Btn("拒否",Island.blank(),k.click,0xFFE5483D));
   k.buttons.add(new Island.Btn("応答",Island.blank(),k.click,0xFF2FA84F));
  }else if(kind==Island.NAV){k.title="300 m 先を右折";k.text="テスト通り";}
  else{k.title="テスト通知";k.text="島に表示されています";}
  return k;
 }
}