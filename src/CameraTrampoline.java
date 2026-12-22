package local.origin.enhance;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Bundle;

public class CameraTrampoline extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true);
        android.content.SharedPreferences prefs = getSharedPreferences("features",0);
        if (!"vivo.intent.action.NFC_BUS_SWINGSPLASH".equals(getIntent().getAction())
                || !prefs.getBoolean("camera",false)) { finish(); return; }
        boolean awake = getSystemService(android.os.PowerManager.class).isInteractive();
        if (!prefs.getBoolean(awake?"awake":"asleep",true)) { finish(); return; }
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null) { finish(); return; }
        boolean locked = km.isKeyguardLocked() || km.isDeviceLocked();
        if (locked && !prefs.getBoolean("locked",true)) { finish(); return; }
        setTurnScreenOn(true);
        String action = locked ? "android.media.action.STILL_IMAGE_CAMERA_SECURE"
                               : "android.media.action.STILL_IMAGE_CAMERA";
        Intent i = new Intent(action);
        i.setPackage(locked ? "com.android.camera" : prefs.getString("target","com.android.camera"));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            if (locked && getPackageManager().resolveActivity(i,android.content.pm.PackageManager.MATCH_SYSTEM_ONLY)==null)
                throw new android.content.ActivityNotFoundException();
            startActivity(i);
        } catch (Exception e) {
            try {
                if (locked || km.isKeyguardLocked() || km.isDeviceLocked()) { finish(); return; }
                Intent l = getPackageManager().getLaunchIntentForPackage("com.android.camera");
                if (l != null) startActivity(l);
            } catch (Exception ignored) { }
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
