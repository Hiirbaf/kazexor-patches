package app.zaxor.extension.messenger;

import android.app.Activity;
import android.os.Bundle;

/**
 * Full-screen edge-to-edge native Activity hosting the Messenger X0R Hush-Grade Control Hub.
 * Reachable via zaxor-messenger://settings, dynamic launcher shortcut, Messenger Menu tab,
 * logo long-press, and the floating X0R quick pill.
 */
public final class MessengerSettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        MessengerSettings.init(this);
        boolean light = MessengerSettings.resolveUiLight(this);
        setTheme(light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(savedInstanceState);
        MessengerSettingsDialog.mountOnActivity(this);
    }

    @Override
    protected void onDestroy() {
        MessengerSettingsDialog.dismissForActivity(this);
        MessengerSettingsDialog.refreshHostPolicies();
        super.onDestroy();
    }
}
