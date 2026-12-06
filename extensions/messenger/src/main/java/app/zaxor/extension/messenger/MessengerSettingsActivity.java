package app.zaxor.extension.messenger;

import android.app.Activity;
import android.os.Bundle;

/**
 * Translucent Activity hosting the Messenger X0R Settings Dialog.
 * Reachable via zaxor-messenger://settings, dynamic launcher shortcut, and in-app banners.
 */
public final class MessengerSettingsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerSettings.init(this);
        MessengerSettingsDialog.show(this, this::finish);
    }
}
