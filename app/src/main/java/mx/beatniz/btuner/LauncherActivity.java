package mx.beatniz.btuner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Keeps the tuner task independent of the replaceable home-screen icon. */
public final class LauncherActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Intent open=MainActivity.themedTaskIntent(this)
            .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if(getResources().getBoolean(R.bool.rgds_dual_screen) && android.os.Build.VERSION.SDK_INT>=26){
            android.app.ActivityOptions options=android.app.ActivityOptions.makeBasic();
            options.setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY);
            startActivity(open,options.toBundle());
        }else startActivity(open);
        finish();
    }
}
