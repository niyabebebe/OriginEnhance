package local.origin.enhance;
import android.os.*;
import android.app.Activity;
import android.util.Log;
public class Circle extends Activity {
 public void onCreate(Bundle state) {
  super.onCreate(state);
  overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,0,0);
  overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE,0,0);
  finish();
  overridePendingTransition(0,0);
  new Handler(Looper.getMainLooper()).postDelayed(Circle::invoke,220);
 }
 static boolean invoke(){
  Parcel in=Parcel.obtain(),out=Parcel.obtain();
  try {
   IBinder v=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"voiceinteraction");
   String name="com.android.internal.app.IVoiceInteractionManagerService";
   if((Build.VERSION.SDK_INT!=36&&Build.VERSION.SDK_INT!=37) || !name.equals(v.getInterfaceDescriptor())) throw new IllegalStateException();
   Bundle b=new Bundle();
   b.putInt("omni.entry_point",1);
   b.putLong("invocation_time_ms",SystemClock.elapsedRealtime());
   in.writeInterfaceToken(name); in.writeStrongBinder(null);
   in.writeTypedObject(b,0); in.writeInt(7); in.writeString("OriginEnhance");
   if(!v.transact(3,in,out,0)) throw new IllegalStateException();
   out.readException();
   return out.readBoolean();
  }catch(Exception e){Log.e("OriginEnhance","Omni unavailable",e);return false;}
  finally{out.recycle();in.recycle();}
 }
}

