// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptLockActivity.java
// Java / Android API 26+ / Translucent biometric / PIN credential guard Activity

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

/**
 * Displays the system device-credential / biometric authentication screen above ChatGPT and keeps
 * conversations hidden behind an opaque dark scrim until authentication succeeds.
 */
@SuppressWarnings("deprecation")
public final class ChatGptLockActivity extends Activity {

    private static final int REQ_CONFIRM_CREDENTIAL = 0x5A01;
    private static final String STATE_PROMPT_LAUNCHED = "zaxor_prompt_launched";
    private boolean promptLaunched;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ChatGptAppLock.registerLockActivity(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        View scrim = new View(this);
        scrim.setBackgroundColor(Color.BLACK);
        setContentView(scrim);

        promptLaunched = savedInstanceState != null && savedInstanceState.getBoolean(STATE_PROMPT_LAUNCHED, false);
        if (!promptLaunched) {
            launchCredentialPrompt();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!promptLaunched) {
            launchCredentialPrompt();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_PROMPT_LAUNCHED, promptLaunched);
    }

    private void launchCredentialPrompt() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            ChatGptAppLock.markUnlocked();
            finish();
            return;
        }
        Intent confirm = km.createConfirmDeviceCredentialIntent(
                ChatGptI18n.t("Unlock ChatGPT", "Mở khóa ChatGPT"),
                ChatGptI18n.t("Verify your identity to access ChatGPT",
                        "Xác thực vân tay, khuôn mặt hoặc mã PIN để mở ChatGPT")
        );
        if (confirm == null) {
            ChatGptLogger.warn("AppLock", "Confirm credential intent unavailable; failing closed");
            failClosed();
            return;
        }
        try {
            promptLaunched = true;
            startActivityForResult(confirm, REQ_CONFIRM_CREDENTIAL);
        } catch (Throwable t) {
            promptLaunched = false;
            ChatGptLogger.warn("AppLock", "Credential prompt failed; failing closed: " + t.getMessage());
            failClosed();
        }
    }

    private void failClosed() {
        ChatGptAppLock.markDismissedLocked();
        moveTaskToBack(true);
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CONFIRM_CREDENTIAL) {
            promptLaunched = false;
            if (resultCode == RESULT_OK) {
                ChatGptAppLock.markUnlocked();
                finish();
                overridePendingTransition(0, 0);
            } else {
                failClosed();
            }
        }
    }

    @Override
    public void onBackPressed() {
        failClosed();
    }

    @Override
    protected void onDestroy() {
        ChatGptAppLock.unregisterLockActivity(this);
        super.onDestroy();
    }
}
