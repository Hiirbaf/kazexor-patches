package app.zaxor.extension.messenger;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;

/**
 * Translucent Activity hosting the Messenger X0R Settings Dialog.
 * Reachable via zaxor-messenger://settings, dynamic launcher shortcut, and in-app banners.
 * Properly dismisses its dialog in {@link #onDestroy()} to prevent WindowLeaked errors on rotation/theme changes.
 */
public final class MessengerSettingsActivity extends Activity {
    private AlertDialog activeDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MessengerSettings.init(this);
        activeDialog = MessengerSettingsDialog.show(this, () -> {
            if (!isFinishing() && !isDestroyed()) {
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        MessengerSettingsDialog.dismissActiveChildDialog();
        AlertDialog d = activeDialog;
        activeDialog = null;
        if (d != null) {
            try {
                d.setOnDismissListener(null);
                if (d.isShowing()) {
                    d.dismiss();
                }
            } catch (Throwable ignored) {}
        }
        super.onDestroy();
    }
}
