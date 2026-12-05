// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptSettingsActivity.java
// Java / Android API 26+ / Standalone deep-link & launcher-shortcut host Activity for Zaxor ChatGPT Settings

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.os.Bundle;

/**
 * Fallback & deep-link host activity ({@code zaxor-chatgpt://settings}) that opens
 * {@link ChatGptSettingsDialog} and finishes cleanly when dismissed.
 */
public final class ChatGptSettingsActivity extends Activity {

    private ChatGptSettingsDialog dialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ChatGptSettings.init(this);
        ChatGptRuntime.applyWindowPreferences(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ChatGptRuntime.applyWindowPreferences(this);
        if (ChatGptAppLock.isLocked(this)) {
            ChatGptAppLock.launchLockScreen(this);
            return;
        }
        if (dialog == null || !dialog.isShowing()) {
            dialog = new ChatGptSettingsDialog(this);
            dialog.setOnDismissListener(d -> {
                if (!isFinishing() && !isDestroyed()) {
                    finish();
                }
            });
            dialog.show();
        }
    }

    @Override
    protected void onDestroy() {
        if (dialog != null) {
            try {
                dialog.setOnDismissListener(null);
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
            } catch (Throwable ignored) {
            }
            dialog = null;
        }
        super.onDestroy();
    }
}
