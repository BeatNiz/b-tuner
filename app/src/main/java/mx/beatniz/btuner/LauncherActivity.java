package mx.beatniz.btuner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Keeps the tuner task independent of the replaceable home-screen icon. */
public final class LauncherActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Intent open=new Intent(this,MainActivity.class)
            .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(open);
        finish();
    }
}
