package local.origin.enhance;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;

/** The island card for a one-time code, and the tap that copies it. */
public final class CodeCopy extends BroadcastReceiver {
 static final int HOLD_MS=120000;

 static Island.Card card(Context c,int id,String code,String app,android.graphics.drawable.Icon icon){
  Island.Card k=new Island.Card();
  k.title=spaced(code);k.text="確認コード";k.app=app;k.icon=icon;k.pill=code;
  k.click=PendingIntent.getBroadcast(c,id,new Intent(c,CodeCopy.class).putExtra("code",code).putExtra("id",id),
   PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  k.buttons.add(new Island.Btn("コピー",Island.blank(),k.click,0xFF3478F6));
  return k;
 }
 static String spaced(String s){int h=(s.length()+1)/2;return s.length()<6?s:s.substring(0,h)+" "+s.substring(h);}

 @Override public void onReceive(Context c,Intent i){
  String code=i.getStringExtra("code");if(code==null)return;
  ClipData clip=ClipData.newPlainText("確認コード",code);
  PersistableBundle x=new PersistableBundle();
  x.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true); // keep it out of clipboard previews
  clip.getDescription().setExtras(x);
  boolean ok=true;
  try{c.getSystemService(ClipboardManager.class).setPrimaryClip(clip);}catch(RuntimeException e){ok=false;}
  Toast.makeText(c,ok?"確認コードをコピーしました":"コピーできませんでした",Toast.LENGTH_SHORT).show();
  if(ok)Island.end(c,i.getIntExtra("id",0),Island.SCENE_GENERIC);
 }

}