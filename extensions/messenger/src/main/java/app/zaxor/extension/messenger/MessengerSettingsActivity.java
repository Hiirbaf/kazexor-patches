package app.zaxor.extension.messenger;

import android.app.Activity;
import android.os.Bundle;

/**
 * Full-screen edge-to-edge native Activity hosting the Messenger X0R Studio v5 Control Hub.
 * Supports smooth Category Drill-Down back-stack navigation before exiting.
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
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (MessengerSettingsDialog.handleBackPress(this)) {
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        MessengerSettingsDialog.dismissForActivity(this);
        MessengerSettingsDialog.refreshHostPolicies();
        super.onDestroy();
    }
}
