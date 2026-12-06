package app.zaxor.extension.instagram;

import android.app.Activity;
import android.os.Bundle;

/**
 * Translucent host Activity for zaxor-instagram://settings deep links & launcher shortcut.
 * Applies FLAG_SECURE when App Lock Shield is enabled and enforces PIN App Lock if configured.
 */
public final class InstagramSettingsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InstagramSettings.init(this);
        InstagramLogger.init(this);
        InstagramRuntime.applySecureFlagPolicy(getWindow());
        InstagramSettingsDialog.show(this, new Runnable() {
            @Override
            public void run() {
                if (!isFinishing() && !isDestroyed()) {
                    finish();
                    overridePendingTransition(0, 0);
                }
            }
        });
        InstagramRuntime.enforceAppLockOverlay(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        InstagramRuntime.applySecureFlagPolicy(getWindow());
        InstagramRuntime.enforceAppLockOverlay(this);
    }

    @Override
    protected void onDestroy() {
        InstagramSettingsDialog.dismissForActivity(this);
        super.onDestroy();
    }
}
